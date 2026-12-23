// Ratpack-level oracle driver (not derived code: written for this project).
//
// usage: oracle-ratpack "<history>"      history = comma-separated radix/precision pairs, each one a
//                                         ChangeConstants(radix, precision) call applied in order at
//                                         start-up ("" = none). One process serves one history.
// stdin : one request per line, TAB-separated:
//             op  radix  precision  arg...
// stdout: one line per request: the result, or "throw:0x<code>" (calculation error), or "throw:unknown".
//
// Encodings
//   number  S:E:L0,L1,...   S = + or -, E = exponent (decimal), Li = limbs in hex, mant[0] first
//   rat     <number>|<number>   numerator|denominator
//   int     decimal
//   bool    true | false
//   text    escaped: \t \n \\
#include <fstream>
#include <codecvt>
#include <cstdint>
#include <functional>
#include <iostream>
#include <locale>
#include <map>
#include <sstream>
#include <string>
#include <vector>

#include "ratpak.h"

extern uint32_t rattoUi32(PRAT prat, uint32_t radix, int32_t precision);

using Args = std::vector<std::string>;

static std::string hex(uint32_t v)
{
    std::ostringstream o;
    o << std::hex << v;
    return o.str();
}

static std::string unesc(const std::string& s)
{
    std::string o;
    for (size_t i = 0; i < s.size(); i++)
    {
        if (s[i] == '\\' && i + 1 < s.size())
        {
            char n = s[++i];
            o += n == 't' ? '\t' : n == 'n' ? '\n' : n;
        }
        else
            o += s[i];
    }
    return o;
}
static std::string esc(const std::string& s)
{
    std::string o;
    for (char c : s)
    {
        if (c == '\t') o += "\\t";
        else if (c == '\n') o += "\\n";
        else if (c == '\\') o += "\\\\";
        else o += c;
    }
    return o;
}
static std::wstring wide(const std::string& s)
{
    std::wstring_convert<std::codecvt_utf8<wchar_t>> c;
    return c.from_bytes(s);
}
static std::string narrow(const std::wstring& s)
{
    std::wstring_convert<std::codecvt_utf8<wchar_t>> c;
    return c.to_bytes(s);
}

static std::vector<std::string> split(const std::string& s, char sep)
{
    std::vector<std::string> out;
    std::string cur;
    for (char c : s)
    {
        if (c == sep) { out.push_back(cur); cur.clear(); }
        else cur += c;
    }
    out.push_back(cur);
    return out;
}

static PNUMBER parseNum(const std::string& s)
{
    auto p = split(s, ':');
    if (p.size() != 3 || (p[0] != "+" && p[0] != "-")) throw std::runtime_error("bad number " + s);
    std::vector<std::string> limbs;
    if (!p[2].empty()) limbs = split(p[2], ',');
    PNUMBER n = _createnum(static_cast<uint32_t>(limbs.size()));
    n->sign = p[0] == "+" ? 1 : -1;
    n->exp = std::stoi(p[1]);
    n->cdigit = static_cast<int32_t>(limbs.size());
    for (size_t i = 0; i < limbs.size(); i++) n->mant[i] = static_cast<MANTTYPE>(std::stoul(limbs[i], nullptr, 16));
    return n;
}
static PRAT parseRat(const std::string& s)
{
    auto p = split(s, '|');
    if (p.size() != 2) throw std::runtime_error("bad rat " + s);
    PRAT r = _createrat();
    r->pp = parseNum(p[0]);
    r->pq = parseNum(p[1]);
    return r;
}
static std::string fmtNum(PNUMBER n)
{
    if (n == nullptr) return "null"; // StringToNumber rejects input with no digits by returning nullptr
    std::string o = n->sign < 0 ? "-" : "+";
    o += ":" + std::to_string(n->exp) + ":";
    for (int32_t i = 0; i < n->cdigit; i++)
    {
        if (i) o += ",";
        o += hex(n->mant[i]);
    }
    return o;
}
static std::string fmtRat(PRAT r) { return r == nullptr ? std::string("null") : fmtNum(r->pp) + "|" + fmtNum(r->pq); }

// declared differently or not at all in ratpak.h, defined in trans.cpp / itrans.cpp / itransh.cpp
void sinrat(PRAT* px, uint32_t radix, int32_t precision);
void acosanglerat(PRAT* pa, AngleType angletype, uint32_t radix, int32_t precision);

using Handler = std::function<std::string(uint32_t radix, int32_t prec, const Args& a)>;

static std::map<std::string, Handler> ops()
{
    std::map<std::string, Handler> m;
    auto I = [](const std::string& s) { return static_cast<int32_t>(std::stoll(s)); };
    auto U = [](const std::string& s) { return static_cast<uint32_t>(std::stoull(s)); };
    // constants held by the engine after the history (name = upstream variable name)
    m["const"] = [](uint32_t, int32_t, const Args& a) {
        const std::string& n = a.at(0);
        static const std::map<std::string, PNUMBER*> nums = {
            {"num_one", &num_one}, {"num_two", &num_two}, {"num_five", &num_five}, {"num_six", &num_six}, {"num_ten", &num_ten}};
        static const std::map<std::string, PRAT*> rats = {
            {"ln_ten", &ln_ten}, {"ln_two", &ln_two}, {"rat_zero", &rat_zero}, {"rat_neg_one", &rat_neg_one}, {"rat_one", &rat_one},
            {"rat_two", &rat_two}, {"rat_six", &rat_six}, {"rat_half", &rat_half}, {"rat_ten", &rat_ten}, {"pt_eight_five", &pt_eight_five},
            {"pi", &pi}, {"pi_over_two", &pi_over_two}, {"two_pi", &two_pi}, {"one_pt_five_pi", &one_pt_five_pi},
            {"e_to_one_half", &e_to_one_half}, {"rat_exp", &rat_exp}, {"rad_to_deg", &rad_to_deg}, {"rad_to_grad", &rad_to_grad},
            {"rat_qword", &rat_qword}, {"rat_dword", &rat_dword}, {"rat_word", &rat_word}, {"rat_byte", &rat_byte},
            {"rat_360", &rat_360}, {"rat_400", &rat_400}, {"rat_180", &rat_180}, {"rat_200", &rat_200}, {"rat_nRadix", &rat_nRadix},
            {"rat_smallest", &rat_smallest}, {"rat_negsmallest", &rat_negsmallest}, {"rat_max_exp", &rat_max_exp},
            {"rat_min_exp", &rat_min_exp}, {"rat_max_fact", &rat_max_fact}, {"rat_min_fact", &rat_min_fact},
            {"rat_max_i32", &rat_max_i32}, {"rat_min_i32", &rat_min_i32}};
        if (n == "g_ratio") return std::to_string(g_ratio);
        auto i = nums.find(n);
        if (i != nums.end()) return *i->second ? fmtNum(*i->second) : std::string("null");
        auto j = rats.find(n);
        if (j != rats.end()) return *j->second ? fmtRat(*j->second) : std::string("null");
        throw std::runtime_error("unknown constant " + n);
    };
    // number -> number, binary with radix
    m["addnum"] = [](uint32_t r, int32_t, const Args& a) { PNUMBER x = parseNum(a.at(0)); addnum(&x, parseNum(a.at(1)), r); return fmtNum(x); };
    m["mulnum"] = [](uint32_t r, int32_t, const Args& a) { PNUMBER x = parseNum(a.at(0)); mulnum(&x, parseNum(a.at(1)), r); return fmtNum(x); };
    m["remnum"] = [](uint32_t r, int32_t, const Args& a) { PNUMBER x = parseNum(a.at(0)); remnum(&x, parseNum(a.at(1)), r); return fmtNum(x); };
    m["divnum"] = [](uint32_t r, int32_t p, const Args& a) { PNUMBER x = parseNum(a.at(0)); divnum(&x, parseNum(a.at(1)), r, p); return fmtNum(x); };
    m["mulnumx"] = [](uint32_t, int32_t, const Args& a) { PNUMBER x = parseNum(a.at(0)); mulnumx(&x, parseNum(a.at(1))); return fmtNum(x); };
    m["divnumx"] = [](uint32_t, int32_t p, const Args& a) { PNUMBER x = parseNum(a.at(0)); divnumx(&x, parseNum(a.at(1)), p); return fmtNum(x); };
    m["gcd"] = [](uint32_t, int32_t, const Args& a) { return fmtNum(gcd(parseNum(a.at(0)), parseNum(a.at(1)))); };
    m["numpowi32"] = [I](uint32_t r, int32_t p, const Args& a) { PNUMBER x = parseNum(a.at(0)); numpowi32(&x, I(a.at(1)), r, p); return fmtNum(x); };
    m["numpowi32x"] = [I](uint32_t, int32_t, const Args& a) { PNUMBER x = parseNum(a.at(0)); numpowi32x(&x, I(a.at(1))); return fmtNum(x); };
    m["equnum"] = [](uint32_t, int32_t, const Args& a) { return std::string(equnum(parseNum(a.at(0)), parseNum(a.at(1))) ? "true" : "false"); };
    m["lessnum"] = [](uint32_t, int32_t, const Args& a) { return std::string(lessnum(parseNum(a.at(0)), parseNum(a.at(1))) ? "true" : "false"); };
    m["zernum"] = [](uint32_t, int32_t, const Args& a) { return std::string(zernum(parseNum(a.at(0))) ? "true" : "false"); };
    // conversions
    m["i32tonum"] = [I](uint32_t r, int32_t, const Args& a) { return fmtNum(i32tonum(I(a.at(0)), r)); };
    m["Ui32tonum"] = [U](uint32_t r, int32_t, const Args& a) { return fmtNum(Ui32tonum(U(a.at(0)), r)); };
    m["i32torat"] = [I](uint32_t, int32_t, const Args& a) { return fmtRat(i32torat(I(a.at(0)))); };
    m["Ui32torat"] = [U](uint32_t, int32_t, const Args& a) { return fmtRat(Ui32torat(U(a.at(0)))); };
    m["numtorat"] = [](uint32_t r, int32_t, const Args& a) { return fmtRat(numtorat(parseNum(a.at(0)), r)); };
    m["nRadixxtonum"] = [](uint32_t r, int32_t p, const Args& a) { return fmtNum(nRadixxtonum(parseNum(a.at(0)), r, p)); };
    m["numtonRadixx"] = [](uint32_t r, int32_t, const Args& a) { return fmtNum(numtonRadixx(parseNum(a.at(0)), r)); };
    m["numtoi32"] = [](uint32_t r, int32_t, const Args& a) { return std::to_string(numtoi32(parseNum(a.at(0)), r)); };
    m["i32factnum"] = [I](uint32_t r, int32_t, const Args& a) { return fmtNum(i32factnum(I(a.at(0)), r)); };
    m["i32prodnum"] = [I](uint32_t r, int32_t, const Args& a) { return fmtNum(i32prodnum(I(a.at(0)), I(a.at(1)), r)); };
    m["rattoi32"] = [](uint32_t r, int32_t p, const Args& a) { return std::to_string(rattoi32(parseRat(a.at(0)), r, p)); };
    m["rattoUi32"] = [](uint32_t r, int32_t p, const Args& a) { return std::to_string(rattoUi32(parseRat(a.at(0)), r, p)); };
    m["rattoUi64"] = [](uint32_t r, int32_t p, const Args& a) { return std::to_string(rattoUi64(parseRat(a.at(0)), r, p)); };
    // rational arithmetic
    auto rat2 = [&m](const char* name, void (*f)(PRAT*, PRAT, int32_t)) {
        m[name] = [f](uint32_t, int32_t p, const Args& a) { PRAT x = parseRat(a.at(0)); f(&x, parseRat(a.at(1)), p); return fmtRat(x); };
    };
    rat2("addrat", addrat);
    rat2("subrat", subrat);
    rat2("_addrat", _addrat);
    rat2("_subrat", _subrat);
    rat2("mulrat", mulrat);
    rat2("divrat", divrat);
    m["trimit"] = [](uint32_t, int32_t p, const Args& a) { PRAT x = parseRat(a.at(0)); trimit(&x, p); return fmtRat(x); };
    m["gcdrat"] = [](uint32_t, int32_t p, const Args& a) { PRAT x = parseRat(a.at(0)); gcdrat(&x, p); return fmtRat(x); };
    m["flatrat"] = [](uint32_t r, int32_t p, const Args& a) { PRAT x = parseRat(a.at(0)); flatrat(x, r, p); return fmtRat(x); };
    m["intrat"] = [](uint32_t r, int32_t p, const Args& a) { PRAT x = parseRat(a.at(0)); intrat(&x, r, p); return fmtRat(x); };
    m["fracrat"] = [](uint32_t r, int32_t p, const Args& a) { PRAT x = parseRat(a.at(0)); fracrat(&x, r, p); return fmtRat(x); };
    m["ratpowi32"] = [I](uint32_t, int32_t p, const Args& a) { PRAT x = parseRat(a.at(0)); ratpowi32(&x, I(a.at(1)), p); return fmtRat(x); };
    // function layer: unary with radix and precision, unary with precision, binary, and angle-unit variants
    auto un_rp = [&m](const char* name, void (*f)(PRAT*, uint32_t, int32_t)) {
        m[name] = [f](uint32_t r, int32_t p, const Args& a) { PRAT x = parseRat(a.at(0)); f(&x, r, p); return fmtRat(x); };
    };
    un_rp("exprat", exprat); un_rp("sinrat", sinrat); un_rp("cosrat", cosrat); un_rp("tanrat", tanrat);
    un_rp("asinrat", asinrat); un_rp("acosrat", acosrat); un_rp("atanrat", atanrat);
    un_rp("sinhrat", sinhrat); un_rp("coshrat", coshrat); un_rp("tanhrat", tanhrat);
    un_rp("asinhrat", asinhrat); un_rp("acoshrat", acoshrat); un_rp("factrat", factrat);
    auto un_p = [&m](const char* name, void (*f)(PRAT*, int32_t)) {
        m[name] = [f](uint32_t, int32_t p, const Args& a) { PRAT x = parseRat(a.at(0)); f(&x, p); return fmtRat(x); };
    };
    un_p("_exprat", _exprat); un_p("lograt", lograt); un_p("_lograt", _lograt); un_p("log10rat", log10rat); un_p("atanhrat", atanhrat);
    auto bin_rp = [&m](const char* name, void (*f)(PRAT*, PRAT, uint32_t, int32_t)) {
        m[name] = [f](uint32_t r, int32_t p, const Args& a) { PRAT x = parseRat(a.at(0)); f(&x, parseRat(a.at(1)), r, p); return fmtRat(x); };
    };
    bin_rp("powrat", powrat); bin_rp("rootrat", rootrat); bin_rp("lshrat", lshrat); bin_rp("rshrat", rshrat);
    bin_rp("andrat", andrat); bin_rp("orrat", orrat); bin_rp("xorrat", xorrat);
    m["remrat"] = [](uint32_t, int32_t, const Args& a) { PRAT x = parseRat(a.at(0)); remrat(&x, parseRat(a.at(1))); return fmtRat(x); };
    m["modrat"] = [](uint32_t, int32_t, const Args& a) { PRAT x = parseRat(a.at(0)); modrat(&x, parseRat(a.at(1))); return fmtRat(x); };
    auto angle = [&m, I](const char* name, void (*f)(PRAT*, AngleType, uint32_t, int32_t)) {
        m[name] = [f, I](uint32_t r, int32_t p, const Args& a) {
            int32_t unit = I(a.at(1));
            if (unit < 0 || unit > 2) throw std::runtime_error("angle unit must be 0 (degrees), 1 (radians) or 2 (gradians)");
            PRAT x = parseRat(a.at(0));
            f(&x, static_cast<AngleType>(unit), r, p);
            return fmtRat(x);
        };
    };
    angle("sinanglerat", sinanglerat); angle("cosanglerat", cosanglerat); angle("tananglerat", tananglerat);
    angle("asinanglerat", asinanglerat); angle("acosanglerat", acosanglerat); angle("atananglerat", atananglerat);
    auto cmp = [&m](const char* name, bool (*f)(PRAT, PRAT, int32_t)) {
        m[name] = [f](uint32_t, int32_t p, const Args& a) { return std::string(f(parseRat(a.at(0)), parseRat(a.at(1)), p) ? "true" : "false"); };
    };
    cmp("rat_equ", rat_equ); cmp("rat_neq", rat_neq); cmp("rat_lt", rat_lt);
    cmp("rat_le", rat_le); cmp("rat_gt", rat_gt); cmp("rat_ge", rat_ge);
    // strings
    m["StringToNumber"] = [](uint32_t r, int32_t p, const Args& a) { return fmtNum(StringToNumber(wide(unesc(a.at(0))), r, p)); };
    m["StringToRat"] = [](uint32_t r, int32_t p, const Args& a) {
        return fmtRat(StringToRat(a.at(0) == "true", wide(unesc(a.at(1))), a.at(2) == "true", wide(unesc(a.at(3))), r, p));
    };
    m["NumberToString"] = [I](uint32_t r, int32_t p, const Args& a) {
        PNUMBER x = parseNum(a.at(0));
        return esc(narrow(NumberToString(x, static_cast<NumberFormat>(I(a.at(1))), r, p)));
    };
    m["RatToString"] = [I](uint32_t r, int32_t p, const Args& a) {
        PRAT x = parseRat(a.at(0));
        return esc(narrow(RatToString(x, static_cast<NumberFormat>(I(a.at(1))), r, p)));
    };
    return m;
}

int main(int argc, char** argv)
{
    if (argc < 2) { std::cerr << "usage: oracle-ratpack <history>\n"; return 2; }
    try
    {
        for (const auto& call : split(argv[1], ','))
        {
            if (call.empty()) continue;
            auto rp = split(call, '/');
            ChangeConstants(static_cast<uint32_t>(std::stoul(rp.at(0))), std::stoi(rp.at(1)));
        }
    }
    catch (uint32_t code) { std::cerr << "history failed: 0x" << hex(code) << "\n"; return 3; }
    auto table = ops();
    std::string line;
    while (std::getline(std::cin, line))
    {
        auto f = split(line, '\t');
        std::string out;
        try
        {
            auto it = table.find(f.at(0));
            if (it == table.end()) throw std::runtime_error("unknown op " + f[0]);
            out = it->second(static_cast<uint32_t>(std::stoul(f.at(1))), std::stoi(f.at(2)), Args(f.begin() + 3, f.end()));
        }
        catch (uint32_t code) { out = "throw:0x" + hex(code); }
        catch (const std::exception& e) { out = std::string("error:") + e.what(); }
        catch (...) { out = "throw:unknown"; }
        std::cout << out << "\n";
        std::cout.flush();
    }
    return 0;
}
