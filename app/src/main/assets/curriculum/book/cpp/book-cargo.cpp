#include <iostream>
class Cargo {
public:
    virtual ~Cargo() = default;
    virtual int cost(int kg) const = 0;
};
class StandardCargo : public Cargo {
public:
    int cost(int kg) const override { return kg * 3; }
};
class ExpressCargo : public Cargo {
public:
    int cost(int kg) const override { return kg * 5; }
};
void printCost(const char* name, const Cargo& cargo, int kg) {
    std::cout << name << ": " << cargo.cost(kg) << '\n';
}
int main() {
    StandardCargo standard;
    ExpressCargo express;
    printCost("Standard", standard, 4);
    printCost("Express", express, 4);
    return 0;
}
