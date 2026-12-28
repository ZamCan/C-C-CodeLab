#include <stdio.h>
int main(void) {
    const int feePerPage = 50;   /* shillings per printed page */
    const int pages = 6;
    int totalCost = pages * feePerPage;
    printf("Page fees: %d\n", totalCost);
    return 0;
}
