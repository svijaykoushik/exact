// Prints doubles the way CCalcEngine::ProcessCommand(IDC_RAND) does:
//   wstringstream str; str << fixed << setprecision(m_precision) << GenerateRandomNumber();
// stdin: one case per line, "<16 hex digits of the IEEE-754 bits> <precision>".
// stdout: "<bits> TAB <precision> TAB <text>".
#include <cstdint>
#include <cstring>
#include <iomanip>
#include <iostream>
#include <sstream>
#include <string>

int main()
{
    std::string bitsText;
    int precision;
    while (std::cin >> bitsText >> precision)
    {
        uint64_t bits = std::stoull(bitsText, nullptr, 16);
        double d;
        std::memcpy(&d, &bits, sizeof d);
        std::wstringstream str;
        str << std::fixed << std::setprecision(precision) << d;
        std::wstring w = str.str();
        std::string text(w.begin(), w.end()); // ASCII only
        std::cout << bitsText << '\t' << precision << '\t' << text << '\n';
    }
    return 0;
}
