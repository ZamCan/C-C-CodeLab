#include <stdio.h>
int main(void) {
    int km, approved;
    if (scanf("%d %d", &km, &approved) != 2 || km < 0 || km > 1000000 ||
        (approved != 0 && approved != 1)) {
        puts("Invalid input"); return 1;
    }
    int allowance = km * 100;
    if (approved && km > 10) allowance += km * 25;
    printf("Allowance: %d shillings\n", allowance);
    return 0;
}
