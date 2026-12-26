#include <iostream>
#include <iomanip>
int main() {
    double points = 500.0;
    constexpr double target = 850.0, factor = 1.2;
    int round = 0;
    while (points <= target) {
        ++round;
        points *= factor;
        std::cout << "Round " << round << ": " << std::fixed
                  << std::setprecision(2) << points << '\n';
    }
    return 0;
}
