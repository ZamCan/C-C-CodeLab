#include <array>
#include <iomanip>
#include <iostream>
constexpr int GROUPS = 3;
using GroupValues = std::array<int,GROUPS>;
void addRecord(int group, int mark, GroupValues& count, GroupValues& sum) {
    if (group < 1 || group > GROUPS || mark < 0 || mark > 100) return;
    int index = group - 1;
    ++count[index];
    sum[index] += mark;
}
void printMeans(const GroupValues& count, const GroupValues& sum) {
    for (int i = 0; i < GROUPS; ++i) {
        std::cout << "Group " << i + 1 << ": ";
        if (count[i] == 0) std::cout << "No scores\n";
        else std::cout << std::fixed << std::setprecision(1)
                       << static_cast<double>(sum[i]) / count[i] << '\n';
    }
}
int main() {
    GroupValues count{}, sum{};
    addRecord(1,60,count,sum);
    addRecord(3,90,count,sum);
    addRecord(1,80,count,sum);
    printMeans(count,sum);
    return 0;
}
