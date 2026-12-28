#include <iostream>
int minValue(int a, int b) { return a < b ? a : b; }
int main() {
    std::cout << minValue(7,3) << '\n'
              << minValue(5,5) << '\n'
              << minValue(-4,2) << '\n';
    return 0;
}
