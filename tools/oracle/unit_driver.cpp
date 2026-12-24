// Unit-converter oracle driver (not derived code: written for this project). It runs upstream's
// UnitConverter.cpp unchanged, with a data loader that reads the table written by gen_units.py.
//
// usage: oracle-units <table.tsv>        (the table is for one region; see gen_units.py)
// stdin : one scenario per line: space-separated steps, run on a fresh converter
//             cat:<categoryId>        SetCurrentCategory (units and defaults come from the converter)
//             from:<unitId>           SetCurrentUnitTypes(unit, current to unit)
//             to:<unitId>             SetCurrentUnitTypes(current from unit, unit)
//             k:<command>             SendCommand: zero..nine decimal negate backspace clear reset
//             swap                    SwitchActive(current converted text), as the view model does
//         ("-" or an empty line = no steps)
// stdout: one line per scenario, TAB separated:
//             fromText  toText  fromUnitId  toUnitId  categoryId  maxDigitsCount  switchedActive
//         The suggested-values callback is received and ignored.
#include <codecvt>
#include <fstream>
#include <iostream>
#include <locale>
#include <map>
#include <memory>
#include <new>
#include <cstring>
#include <sstream>
#include <string>
#include <vector>

#include "Command.h"
#include "UnitConverter.h"

using namespace UnitConversionManager;
using namespace std;

static wstring widen(const string& s)
{
    wstring_convert<codecvt_utf8<wchar_t>> conv;
    return conv.from_bytes(s);
}

static string narrow(const wstring& s)
{
    wstring_convert<codecvt_utf8<wchar_t>> conv;
    return conv.to_bytes(s);
}

static vector<string> split(const string& s, char sep)
{
    vector<string> out;
    string cur;
    for (char c : s)
    {
        if (c == sep)
        {
            out.push_back(cur);
            cur.clear();
        }
        else
        {
            cur += c;
        }
    }
    out.push_back(cur);
    return out;
}

class TableLoader : public IConverterDataLoader
{
public:
    explicit TableLoader(const string& path)
    {
        ifstream in(path);
        if (!in)
        {
            cerr << "cannot read " << path << endl;
            exit(2);
        }
        string line;
        map<int, Unit> byId;
        vector<pair<int, vector<string>>> ratioRows;
        while (getline(in, line))
        {
            if (line.empty() || line[0] == '#')
            {
                continue;
            }
            auto f = split(line, '\t');
            if (f[0] == "C")
            {
                m_categories.emplace_back(stoi(f[1]), widen(f[3]), f[2] == "1");
            }
            else if (f[0] == "U")
            {
                Unit u(stoi(f[2]), widen(f[6]), widen(f[7]), f[3] == "1", f[4] == "1", f[5] == "1");
                m_units[stoi(f[1])].push_back(u);
                byId.emplace(u.id, u);
            }
            else if (f[0] == "R")
            {
                ratioRows.emplace_back(0, f);
            }
        }
        for (auto& row : ratioRows)
        {
            auto& f = row.second;
            const Unit& from = byId.at(stoi(f[1]));
            const Unit& to = byId.at(stoi(f[2]));
            m_ratios[from][to] = ConversionData(stod(f[3]), stod(f[4]), f[5] == "1");
        }
    }

    void LoadData() override {}
    vector<Category> GetOrderedCategories() override { return m_categories; }
    vector<Unit> GetOrderedUnits(const Category& c) override { return m_units[c.id]; }
    unordered_map<Unit, ConversionData, UnitHash> LoadOrderedRatios(const Unit& u) override { return m_ratios[u]; }
    bool SupportsCategory(const Category&) override { return true; }

private:
    vector<Category> m_categories;
    map<int, vector<Unit>> m_units;
    unordered_map<Unit, unordered_map<Unit, ConversionData, UnitHash>, UnitHash> m_ratios;
};

class Callback : public IUnitConverterVMCallback
{
public:
    void DisplayCallback(const wstring& from, const wstring& to) override
    {
        fromText = from;
        toText = to;
    }
    void SuggestedValueCallback(const vector<tuple<wstring, Unit>>&) override {}
    void MaxDigitsReached() override { ++maxDigits; }

    wstring fromText = L"0";
    wstring toText = L"0";
    int maxDigits = 0;
};

static bool command(const string& name, Command& out)
{
    static const map<string, Command> table = {
        { "zero", Command::Zero },   { "one", Command::One },       { "two", Command::Two },
        { "three", Command::Three }, { "four", Command::Four },     { "five", Command::Five },
        { "six", Command::Six },     { "seven", Command::Seven },   { "eight", Command::Eight },
        { "nine", Command::Nine },   { "decimal", Command::Decimal }, { "negate", Command::Negate },
        { "backspace", Command::Backspace }, { "clear", Command::Clear }, { "reset", Command::Reset },
    };
    auto it = table.find(name);
    if (it == table.end())
    {
        return false;
    }
    out = it->second;
    return true;
}

int main(int argc, char** argv)
{
    if (argc != 2)
    {
        cerr << "usage: oracle-units <table.tsv>" << endl;
        return 2;
    }
    auto loader = make_shared<TableLoader>(argv[1]);
    string line;
    while (getline(cin, line))
    {
        auto cb = make_shared<Callback>();
        // Upstream's constructor never initializes m_fromType and m_toType (Unit() leaves the ids indeterminate), and
        // InitializeSelectedUnits reads them. A converter built on reused memory would inherit the units of the
        // previous scenario, so each one is built in zeroed memory, as in a fresh process.
        alignas(UnitConverter) static unsigned char storage[sizeof(UnitConverter)];
        memset(storage, 0, sizeof(storage));
        shared_ptr<UnitConverter> convOwner(new (storage) UnitConverter(loader), [](UnitConverter* p) { p->~UnitConverter(); });
        UnitConverter& conv = *convOwner;
        conv.Initialize();
        conv.SetViewModelCallback(cb);
        // The view model selects the converter's current category once at start.
        auto init = conv.SetCurrentCategory(conv.GetCurrentCategory());
        vector<Unit> units = get<0>(init);
        Unit fromUnit = get<1>(init);
        Unit toUnit = get<2>(init);
        // Choosing the units on the screen makes the view model call SetCurrentUnitTypes.
        conv.SetCurrentUnitTypes(fromUnit, toUnit);

        auto unitById = [&](int id) {
            for (auto& u : units)
            {
                if (u.id == id)
                {
                    return u;
                }
            }
            cerr << "unit " << id << " is not in the current category" << endl;
            exit(3);
        };

        if (line != "-" && !line.empty())
        {
            for (const auto& step : split(line, ' '))
            {
                if (step.rfind("cat:", 0) == 0)
                {
                    int id = stoi(step.substr(4));
                    bool found = false;
                    for (auto& c : conv.GetCategories())
                    {
                        if (c.id == id)
                        {
                            auto r = conv.SetCurrentCategory(c);
                            units = get<0>(r);
                            fromUnit = get<1>(r);
                            toUnit = get<2>(r);
                            conv.SetCurrentUnitTypes(fromUnit, toUnit);
                            found = true;
                        }
                    }
                    if (!found)
                    {
                        cerr << "category " << id << " unknown" << endl;
                        return 3;
                    }
                }
                else if (step.rfind("from:", 0) == 0)
                {
                    fromUnit = unitById(stoi(step.substr(5)));
                    conv.SetCurrentUnitTypes(fromUnit, toUnit);
                }
                else if (step.rfind("to:", 0) == 0)
                {
                    toUnit = unitById(stoi(step.substr(3)));
                    conv.SetCurrentUnitTypes(fromUnit, toUnit);
                }
                else if (step.rfind("k:", 0) == 0)
                {
                    Command c;
                    if (!command(step.substr(2), c))
                    {
                        cerr << "unknown command " << step << endl;
                        return 3;
                    }
                    conv.SendCommand(c);
                }
                else if (step == "swap")
                {
                    // The view model hands over the converted text and swaps the two fields itself
                    // (SwitchActive raises no display callback).
                    conv.SwitchActive(cb->toText);
                    swap(fromUnit, toUnit);
                    swap(cb->fromText, cb->toText);
                }
                else
                {
                    cerr << "unknown step " << step << endl;
                    return 3;
                }
            }
        }
        cout << narrow(cb->fromText) << '\t' << narrow(cb->toText) << '\t' << fromUnit.id << '\t' << toUnit.id << '\t'
             << conv.GetCurrentCategory().id << '\t' << cb->maxDigits << '\t' << (conv.IsSwitchedActive() ? 1 : 0) << '\n';
    }
    return 0;
}
