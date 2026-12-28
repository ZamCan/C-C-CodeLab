#include <iostream>
int main() {
    int minutes;
    if (!(std::cin >> minutes) || minutes < 0) {
        std::cout << "Invalid time\n"; return 1;
    }
    std::cout << minutes / 60 << " hours, " << minutes % 60 << " minutes\n";
    return 0;
}
