// Oracle driver for the Microsoft Calculator engine (not derived code: written for this project).
// Protocol: one test case per stdin line, a whitespace-separated list of numeric command ids.
// For each line a new manager is created and reset, the commands are sent, and one line is printed:
//   <primary display> TAB <expression display> TAB ok|err
// where TAB, newline and backslash inside the texts are written as \t, \n and \\.
// argv[1] = path to upstream CEngineStrings.resw (en-US).
// argv[2] = "--callbacks" (optional): print a fourth field with the callback counts since the end of the
//   initial reset: "maxdigits=N binop=N input=N norparen=N parens=N" (parens = last SetParenthesisNumber).
//   Without it the output is exactly the three fields above.
// argv[2..]: "--callbacks" and "--state" may be given in any order; "--state" appends one more field (after the
//   callbacks field when both are given), the manager state: see tools/oracle/README.md ("state field").
// A token of a stdin line is either a numeric command id or a manager operation "Name" or "Name:index" (see
//   testdata/manager-ops.tsv); operations call the CalculatorManager function of that name.
#include <codecvt>
#include <cstdlib>
#include <new>
#include <fstream>
#include <iostream>
#include <locale>
#include <map>
#include <regex>
#include <sstream>
#include <string>

#include "CalculatorManager.h"
#include "CalculatorResource.h"
#include "ExpressionCommand.h"
#include "Ratpack/ratpak.h"

using namespace CalculationManager;

static std::string u8(const std::wstring& w)
{
    std::wstring_convert<std::codecvt_utf8<wchar_t>> c;
    return c.to_bytes(w);
}
// CCalcEngine::SettingsChanged() reads m_decimalSeparator before anything has set it (the member is missing from the
// constructor's initializer list). Memory freed by an earlier case would leak its value into the next one, so with a
// non-'.' separator a case could answer differently depending on the cases before it. Zero-filled allocations make
// that read deterministic: the oracle's answer is the one a fresh, zeroed heap gives (see design.md).
void* operator new(std::size_t n)
{
    void* p = std::calloc(1, n ? n : 1);
    if (!p) throw std::bad_alloc();
    return p;
}
void operator delete(void* p) noexcept { std::free(p); }
void operator delete(void* p, std::size_t) noexcept { std::free(p); }

static std::wstring w(const std::string& s)
{
    std::wstring_convert<std::codecvt_utf8<wchar_t>> c;
    return c.from_bytes(s);
}
static std::string esc(const std::string& s)
{
    std::string o;
    for (char ch : s)
    {
        if (ch == '\t') o += "\\t";
        else if (ch == '\n') o += "\\n";
        else if (ch == '\\') o += "\\\\";
        else o += ch;
    }
    return o;
}

struct Res : IResourceProvider
{
    std::map<std::wstring, std::wstring> m;
    explicit Res(const char* path, const std::wstring& dec = L".", const std::wstring& thou = L",", const std::wstring& grp = L"3;0")
    {
        std::ifstream f(path);
        if (!f) { std::cerr << "cannot read " << path << "\n"; std::exit(2); }
        std::string s((std::istreambuf_iterator<char>(f)), {});
        std::regex re("<data name=\"([^\"]+)\"[^>]*>\\s*<value>([^<]*)</value>");
        for (std::sregex_iterator it(s.begin(), s.end(), re), e; it != e; ++it)
            m[w((*it)[1])] = w((*it)[2]);
        // Not present in CEngineStrings.resw; US-locale separators (see design.md, Context).
        m[L"sDecimal"] = dec;
        m[L"sThousand"] = thou;
        m[L"sGrouping"] = grp;
    }
    std::wstring GetCEngineString(std::wstring_view id) override
    {
        auto i = m.find(std::wstring(id));
        return i == m.end() ? L"" : i->second;
    }
};

struct Disp : ICalcDisplay
{
    std::wstring primary, expr;
    bool err = false;
    int maxDigits = 0, binOp = 0, input = 0, noRightParen = 0, parens = 0;
    void resetCounts() { maxDigits = binOp = input = noRightParen = parens = 0; added.clear(); memChanged.clear(); memList = 0; }
    void SetPrimaryDisplay(const std::wstring& t, bool e) override { primary = t; err = e; }
    void SetIsInError(bool e) override { err = e; }
    void SetExpressionDisplay(
        std::shared_ptr<std::vector<std::pair<std::wstring, int>>> const& t,
        std::shared_ptr<std::vector<std::shared_ptr<IExpressionCommand>>> const&) override
    {
        expr.clear();
        for (auto& p : *t) expr += p.first;
    }
    void SetParenthesisNumber(unsigned n) override { parens = static_cast<int>(n); }
    void OnNoRightParenAdded() override { ++noRightParen; }
    void MaxDigitsReached() override { ++maxDigits; }
    void BinaryOperatorReceived() override { ++binOp; }
    std::vector<unsigned> added, memChanged;
    std::vector<std::wstring> memory;
    int memList = 0;
    void OnHistoryItemAdded(unsigned i) override { added.push_back(i); }
    void SetMemorizedNumbers(const std::vector<std::wstring>& m) override { memory = m; ++memList; }
    void MemoryItemChanged(unsigned i) override { memChanged.push_back(i); }
    void InputChanged() override { ++input; }
};


// Serializes the commands of a history item: one token per command, joined by spaces:
//   N:<neg><sci><dec>:c1,c2,...  operand   U:c1[,c2]  unary   B:c  binary   P:c  parenthesis
struct Ser : ISerializeCommandVisitor
{
    std::string out;
    static std::string ids(const std::vector<int>& v)
    {
        std::string o;
        for (size_t i = 0; i < v.size(); ++i) o += (i ? "," : "") + std::to_string(v[i]);
        return o;
    }
    void sep() { if (!out.empty()) out += " "; }
    void Visit(COpndCommand& c) override
    {
        sep();
        out += std::string("N:") + (c.IsNegative() ? "1" : "0") + (c.IsSciFmt() ? "1" : "0") + (c.IsDecimalPresent() ? "1" : "0") + ":" + ids(*c.GetCommands());
    }
    void Visit(CUnaryCommand& c) override { sep(); out += "U:" + ids(*c.GetCommands()); }
    void Visit(CBinaryCommand& c) override { sep(); out += "B:" + std::to_string(c.GetCommand()); }
    void Visit(CParentheses& c) override { sep(); out += "P:" + std::to_string(c.GetCommand()); }
};

static std::string joinU(const std::vector<unsigned>& v)
{
    std::string o;
    for (size_t i = 0; i < v.size(); ++i) o += (i ? "," : "") + std::to_string(v[i]);
    return o;
}

// The state field: sections separated by U+241D, items by U+241E, parts of an item by U+241F:
//   memory=<last list reported by SetMemorizedNumbers>
//   history=<expression><result><serialized commands> of each item of the manager's current list
//   added=<indexes reported by OnHistoryItemAdded> memchanged=<indexes reported by MemoryItemChanged>
//   memlist=<number of SetMemorizedNumbers calls>   (counts since the end of the initial reset)
//   radix=<hex><dec><oct><bin with grouping><bin without grouping>   (only with --radix; GetResultForRadix at precision 64,
//   as StandardCalculatorViewModel.UpdateProgrammerPanelDisplay calls it; items separated by U+241E)
static bool g_radix = false;

static std::string stateField(CalculatorManager& cm, const Disp& d)
{
    const std::string rs = u8(L"\u241D"), us = u8(L"\u241E"), gs = u8(L"\u241F");
    std::string o = "memory=";
    for (size_t i = 0; i < d.memory.size(); ++i) o += (i ? us : "") + u8(d.memory[i]);
    o += rs + "history=";
    auto const& items = cm.GetHistoryItems();
    for (size_t i = 0; i < items.size(); ++i)
    {
        Ser ser;
        for (auto const& c : *items[i]->historyItemVector.spCommands) c->Accept(ser);
        o += (i ? us : "") + u8(items[i]->historyItemVector.expression) + gs + u8(items[i]->historyItemVector.result) + gs + ser.out;
    }
    o += rs + "added=" + joinU(d.added) + rs + "memchanged=" + joinU(d.memChanged) + rs + "memlist=" + std::to_string(d.memList);
    if (g_radix)
    {
        o += rs + "radix=" + u8(cm.GetResultForRadix(16, 64, true)) + us + u8(cm.GetResultForRadix(10, 64, true)) + us +
             u8(cm.GetResultForRadix(8, 64, true)) + us + u8(cm.GetResultForRadix(2, 64, true)) + us + u8(cm.GetResultForRadix(2, 64, false));
    }
    return o;
}

static bool applyOp(CalculatorManager& cm, const std::string& tok)
{
    std::string name = tok;
    int idx = 0;
    auto colon = tok.find(':');
    if (colon != std::string::npos)
    {
        name = tok.substr(0, colon);
        idx = std::stoi(tok.substr(colon + 1));
    }
    unsigned u = static_cast<unsigned>(idx);
    if (name == "MemorizeNumber") cm.MemorizeNumber();
    else if (name == "MemorizedNumberClearAll") cm.MemorizedNumberClearAll();
    else if (name == "MemorizedNumberLoad") cm.MemorizedNumberLoad(u);
    else if (name == "MemorizedNumberAdd") cm.MemorizedNumberAdd(u);
    else if (name == "MemorizedNumberSubtract") cm.MemorizedNumberSubtract(u);
    else if (name == "MemorizedNumberClear") cm.MemorizedNumberClear(u);
    else if (name == "RemoveHistoryItem") cm.RemoveHistoryItem(u);
    else if (name == "ClearHistory") cm.ClearHistory();
    else if (name == "HistoryLoadMode") cm.SetInHistoryItemLoadMode(idx != 0);
    else if (name == "SetRadixHex") cm.SetRadix(RadixType::Hex);
    else if (name == "SetRadixDecimal") cm.SetRadix(RadixType::Decimal);
    else if (name == "SetRadixOctal") cm.SetRadix(RadixType::Octal);
    else if (name == "SetRadixBinary") cm.SetRadix(RadixType::Binary);
    else if (name == "Reset") cm.Reset();
    else if (name == "ResetKeepMemory") cm.Reset(false);
    else return false;
    return true;
}

int main(int argc, char** argv)
{
    if (argc < 2) { std::cerr << "usage: oracle CEngineStrings.resw\n"; return 2; }
    bool callbacks = false, state = false;
    std::wstring dec = L".", thou = L",", grp = L"3;0";
    for (int i = 2; i < argc; ++i)
    {
        std::string a = argv[i];
        if (a == "--callbacks") callbacks = true;
        else if (a == "--state") state = true;
        else if (a == "--radix") g_radix = true;
        else if ((a == "--decimal" || a == "--thousand" || a == "--grouping") && i + 1 < argc)
        {
            std::wstring v = w(argv[++i]);
            (a == "--decimal" ? dec : a == "--thousand" ? thou : grp) = v;
        }
        else { std::cerr << "unknown option " << a << "\n"; return 2; }
    }
    Res r(argv[1], dec, thou, grp);
    Disp d;
    std::string line;
    while (std::getline(std::cin, line))
    {
        // A fresh manager per case: Reset() clears the memory of the standard engine only, so a long-lived
        // manager would leak the scientific and programmer engines' memory value into the next case.
        SetDecimalSeparator(L'.'); // a case starts as in a fresh process
        CalculatorManager cm(&d, &r);
        d.primary.clear();
        d.expr.clear();
        d.err = false;
        cm.Reset(); // Reset reports the initial display through the callbacks
        d.resetCounts();
        std::istringstream is(line);
        std::string tok;
        while (is >> tok)
        {
            if (tok[0] >= '0' && tok[0] <= '9') cm.SendCommand(static_cast<Command>(std::stoi(tok)));
            else if (!applyOp(cm, tok)) { std::cerr << "unknown operation " << tok << "\n"; return 3; }
        }
        std::cout << esc(u8(d.primary)) << "\t" << esc(u8(d.expr)) << "\t" << (d.err ? "err" : "ok");
        if (callbacks)
        {
            std::cout << "\tmaxdigits=" << d.maxDigits << " binop=" << d.binOp << " input=" << d.input << " norparen=" << d.noRightParen
                      << " parens=" << d.parens;
        }
        if (state) std::cout << "\t" << esc(stateField(cm, d));
        std::cout << "\n";
        std::cout.flush();
    }
    return 0;
}
