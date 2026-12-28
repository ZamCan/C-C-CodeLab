#include <stdio.h>
int main(void) {
    int minutes;
    if (scanf("%d", &minutes) != 1 || minutes < 0) {
        puts("Invalid time"); return 1;
    }
    printf("%d hours, %d minutes\n", minutes / 60, minutes % 60);
    return 0;
}
