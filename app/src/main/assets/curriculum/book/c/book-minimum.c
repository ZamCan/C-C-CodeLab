#include <stdio.h>
int minValue(int a, int b) { return a < b ? a : b; }
int main(void) {
    printf("%d\n", minValue(7,3));
    printf("%d\n", minValue(5,5));
    printf("%d\n", minValue(-4,2));
    return 0;
}
