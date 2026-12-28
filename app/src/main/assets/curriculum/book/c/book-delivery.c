#include <stdio.h>
int main(void) {
    int km;
    if (scanf("%d", &km) != 1 || km < 0 || km > 1000000) {
        puts("Invalid distance"); return 1;
    }
    const int rate = 400;
    int allowance = km * rate;
    printf("Allowance: %d shillings\n", allowance);
    return 0;
}
