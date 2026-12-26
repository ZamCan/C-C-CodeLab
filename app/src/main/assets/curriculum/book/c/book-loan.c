#include <stdio.h>
int main(void) {
    int registered, overdue;
    if (scanf("%d %d", &registered, &overdue) != 2 ||
        (registered != 0 && registered != 1) || (overdue != 0 && overdue != 1)) {
        puts("Invalid flags"); return 1;
    }
    if (!registered) puts("Register first");
    else if (overdue) puts("Resolve overdue");
    else puts("Loan approved");
    return 0;
}
