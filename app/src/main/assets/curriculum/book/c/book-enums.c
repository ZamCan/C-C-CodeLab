#include <stdio.h>
typedef unsigned int Count;
enum Level { BEGINNER, INTERMEDIATE, ADVANCED };
int main(void) {
    Count levels = 3;
    printf("Beginner: %d\nIntermediate: %d\nAdvanced: %d\n",
           BEGINNER, INTERMEDIATE, ADVANCED);
    return levels == 3 ? 0 : 1;
}
