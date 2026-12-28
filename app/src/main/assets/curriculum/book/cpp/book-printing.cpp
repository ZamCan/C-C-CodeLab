#include <iostream>
int main() {
    int pages;
    if (!(std::cin >> pages) || pages < 1 || pages > 1000000) {
        std::cout << "Invalid count\n"; return 1;
    }
    constexpr int perPage = 50, jobFee = 200;
    std::cout << "Printing cost: " << pages * perPage + jobFee << " shillings\n";
    return 0;
}
