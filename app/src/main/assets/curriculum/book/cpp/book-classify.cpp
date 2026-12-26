#include <iostream>
int main() {
    int score;
    if (!(std::cin >> score) || score < 0 || score > 100) {
        std::cout << "Invalid score\n"; return 1;
    }
    std::cout << (score >= 50 ? "Pass" : "Fail") << '\n';
    return 0;
}
