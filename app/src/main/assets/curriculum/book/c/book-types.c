#include <stdio.h>
#include <stdbool.h>
int main(void) {
    const char grade = 'B';
    const bool pass = 12 >= 10;
    printf("Integer: %d\nReal: %.1f\nGrade: %c\nPass: %s\n",
           7 / 2, 7.0 / 2, grade, pass ? "true" : "false");
    return 0;
}
