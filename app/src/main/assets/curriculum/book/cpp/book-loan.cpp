#include <iostream>
int main() {
    int registered, overdue;
    if (!(std::cin >> registered >> overdue) ||
        (registered != 0 && registered != 1) || (overdue != 0 && overdue != 1)) {
        std::cout << "Invalid flags\n"; return 1;
    }
    if (!registered) std::cout << "Register first\n";
    else if (overdue) std::cout << "Resolve overdue\n";
    else std::cout << "Loan approved\n";
    return 0;
}
