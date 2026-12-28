#include <stdio.h>
int calculateCharge(int quantity, int unitPrice) {
    return quantity * unitPrice;
}
void displayReceipt(int charge) {
    printf("Receipt: %d shillings\n", charge);
}
int main(void) {
    int quantity = 3;       /* data already validated */
    int unitPrice = 250;
    displayReceipt(calculateCharge(quantity, unitPrice));
    return 0;
}
