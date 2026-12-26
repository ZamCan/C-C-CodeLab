#include <iostream>
int main() {
    int km;
    if (!(std::cin >> km) || km < 0 || km > 1000000) {
        std::cout << "Invalid distance\n"; return 1;
    }
    constexpr int rate = 400;
    int allowance = km * rate;
    std::cout << "Allowance: " << allowance << " shillings\n";
    return 0;
}
