#include <iostream>
int main() {
    int km, approved;
    if (!(std::cin >> km >> approved) || km < 0 || km > 1000000 ||
        (approved != 0 && approved != 1)) {
        std::cout << "Invalid input\n"; return 1;
    }
    int allowance = km * 100;
    if (approved && km > 10) allowance += km * 25;
    std::cout << "Allowance: " << allowance << " shillings\n";
    return 0;
}
