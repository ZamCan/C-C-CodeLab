#include <iostream>
int calculateCharge(int quantity, int unitPrice) {
    return quantity * unitPrice;
}
void displayReceipt(int charge) {
    std::cout << "Receipt: " << charge << " shillings\n";
}
int main() {
    const int quantity = 3, unitPrice = 250;
    displayReceipt(calculateCharge(quantity, unitPrice));
    return 0;
}
