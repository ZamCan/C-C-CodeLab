#include <iostream>
int main() {
    constexpr int feePerPage = 50; // shillings per printed page
    const int pages = 6;
    int totalCost = pages * feePerPage;
    std::cout << "Page fees: " << totalCost << '\n';
    return 0;
}
