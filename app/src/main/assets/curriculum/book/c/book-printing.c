#include <stdio.h>
int main(void) {
    int pages;
    if (scanf("%d", &pages) != 1 || pages < 1 || pages > 1000000) {
        puts("Invalid count"); return 1;
    }
    const int perPage = 50, jobFee = 200;
    printf("Printing cost: %d shillings\n", pages * perPage + jobFee);
    return 0;
}
