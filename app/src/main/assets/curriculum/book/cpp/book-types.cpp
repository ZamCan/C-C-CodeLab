#include <iostream>
int main() {
    const char grade = 'B';
    const bool pass = 12 >= 10;
    std::cout << "Integer: " << 7 / 2 << "\nReal: " << 7.0 / 2
              << "\nGrade: " << grade << "\nPass: " << std::boolalpha << pass << '\n';
    return 0;
}
