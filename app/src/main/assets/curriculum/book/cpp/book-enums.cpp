#include <iostream>
using Count = unsigned int;
enum class Level { Beginner, Intermediate, Advanced };
int main() {
    Count levels = 3;
    std::cout << "Beginner: " << static_cast<int>(Level::Beginner)
              << "\nIntermediate: " << static_cast<int>(Level::Intermediate)
              << "\nAdvanced: " << static_cast<int>(Level::Advanced) << '\n';
    return levels == 3 ? 0 : 1;
}
