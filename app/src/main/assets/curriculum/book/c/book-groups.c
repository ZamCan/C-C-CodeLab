#include <stdio.h>
enum { GROUPS = 3 };
void addRecord(int group, int mark, int count[], int sum[]) {
    if (group < 1 || group > GROUPS || mark < 0 || mark > 100) return;
    int index = group - 1;
    ++count[index];
    sum[index] += mark;
}
void printMeans(const int count[], const int sum[]) {
    for (int i = 0; i < GROUPS; ++i) {
        printf("Group %d: ", i + 1);
        if (count[i] == 0) puts("No scores");
        else printf("%.1f\n", (double)sum[i] / count[i]);
    }
}
int main(void) {
    int count[GROUPS] = {0}, sum[GROUPS] = {0};
    addRecord(1,60,count,sum);
    addRecord(3,90,count,sum);
    addRecord(1,80,count,sum);
    printMeans(count,sum);
    return 0;
}
