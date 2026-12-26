#include <stdio.h>
int main(void) {
    int score;
    if (scanf("%d", &score) != 1 || score < 0 || score > 100) {
        puts("Invalid score"); return 1;
    }
    puts(score >= 50 ? "Pass" : "Fail");
    return 0;
}
