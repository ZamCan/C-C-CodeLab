package com.zamcan.codelab;
/** Original academic companion to Rogers Mushabe, Principles of Programming (CCS 2026). */
final class AcademicBook {
    private AcademicBook() {}
    static final String TITLE = "Principles of Programming";
    static final String AUTHOR = "Compiled by Rogers Mushabe";
    static final String EDITION = "CCS 2026 | Year 1, Semester 1";
    static final int LAST_PAGE = 163;
    static final String[] CHAPTERS = {"Problem solving and algorithm development",
        "Program development methods and paradigms","Comparative study of programming languages"};
    static final class Unit {
        final String id,title,section,objective,definition,example,takeaway;
        final int chapter,firstPage,lastPage;
        final String[] method,headers;
        final String[][] rows;
        final String quiz,quizFeedback,exam,model,art,assetBase,sampleInput;
        final String[] options;
        final int correct;
        Unit(String id,int chapter,String title,int firstPage,int lastPage,String section,
                String objective,String definition,String[] method,String example,
                String[] headers,String[][] rows,String takeaway,
                String quiz,String[] options,int correct,String quizFeedback,
                String exam,String model,String art,String assetBase,String sampleInput){
            this.id=id;this.chapter=chapter;this.title=title;this.firstPage=firstPage;this.lastPage=lastPage;
            this.section=section;this.objective=objective;this.definition=definition;this.method=method;
            this.example=example;this.headers=headers;this.rows=rows;this.takeaway=takeaway;
            this.quiz=quiz;this.options=options;this.correct=correct;this.quizFeedback=quizFeedback;
            this.exam=exam;this.model=model;this.art=art;this.assetBase=assetBase;this.sampleInput=sampleInput;
        }
        String reference(){return section+" | PDF pp. "+firstPage+"-"+lastPage;}
        String asset(boolean cpp){
            if(assetBase==null||("book-cargo".equals(assetBase)&&!cpp))return null;
            return "curriculum/book/"+(cpp?"cpp/":"c/")+assetBase+(cpp?".cpp":".c");
        }
    }
    static final Unit[] UNITS={
        new Unit("problem-analysis",1,"Problem definition and analysis",6,16,"Topic 1 §1.1: problem-solving cycle and worked analyses",
            "Specify requirements, inputs, processing, outputs and error policy before implementation.",
            "Problem solving turns a requirement into an implementable and testable procedure. Analysis specifies what must be solved; design specifies how. The cycle is define, analyse, design, implement, test/debug and document. These activities overlap: a failed test can expose a misunderstanding in the specification.",
            new String[]{"State the outcome and constraints", "Describe input, process, output and errors", "Work out boundary and typical cases before coding"},
            "A university printing desk charges 50 shillings per page plus a 200-shilling job fee. A positive whole number of pages is required; cost = 50 × pages + 200.",
            new String[]{"Pages", "Working", "Result"},new String[][]{new String[]{"6", "6 × 50 + 200", "500"}, new String[]{"1", "1 × 50 + 200", "250"}, new String[]{"0 or negative", "Reject", "Invalid count"}},
            "Clarify units, type, volume, accepted range, end-of-input, and the handling of invalid data. The notes illustrate this with temperature conversion and interest: hand calculations reveal requirements before code is written.",
            "Which requirement belongs to error handling?",new String[]{"Reject a negative page count", "Use a rate of 50", "Display shillings"},0,"The error policy specifies how invalid input or processing failure is handled.",
            "Original exam (8 marks): A campus bus charges 800 shillings plus 300 per zone. State the problem, IPO and errors; test 0, 2 and −1 zones.",
            "Problem/formula (2): fare=800+300×zones for nonnegative integer zones. IPO (3): zones, computation, shilling amount. Tests (3): 800, 1400, reject negative.","io","book-printing","6\n"),
        new Unit("algorithm-flow",1,"Algorithms and flowcharts",17,28,"Topic 1 §§1.2–1.2.1: algorithm properties, natural language, flowchart notation",
            "Represent a finite unambiguous algorithm, with all control paths and termination shown.",
            "An algorithm is an ordered collection of definite, effective steps solving a specified class of problems. It is finite and expresses what to do at each step. A program encodes an algorithm in a language. Natural language can be ambiguous; a flowchart shows logical order with linked symbols.",
            new String[]{"Solve representative cases manually", "Choose precise steps and a stopping condition", "Draw flow symbols and label all branches"},
            "Read an integer score. Reject values outside 0–100. Otherwise report pass for score≥50 or fail; every branch terminates.",
            new String[]{"Symbol", "Meaning", "Example"},new String[][]{new String[]{"Oval", "Start/end", "Stop"}, new String[]{"Parallelogram", "Input/output", "Read score"}, new String[]{"Rectangle", "Process", "Compute result"}, new String[]{"Diamond", "Decision", "score≥50?"}, new String[]{"Circle / arrow", "Connector or flow", "Next step"}},
            "Flowcharts are portable and helpful for short designs; a multi-page chart can become difficult to edit. Break larger problems into modules or pseudocode. Check that arrows show true/false and return to the correct test in a loop.",
            "Which symbol is a yes/no decision?",new String[]{"Rectangle", "Diamond", "Parallelogram"},1,"A diamond represents a decision; its outgoing arrows are labelled.",
            "Original exam (8 marks): Give four algorithm properties and draw a flowchart that reads a quantity, rejects a negative value, otherwise displays double the quantity.",
            "Properties (4): definite, finite, effective, correct for specified inputs. Flowchart (4): Start→Read→negative? Yes→Invalid; No→Process 2×quantity→Display; both branches→Stop.","branch","book-classify","72\n"),
        new Unit("decision-tables",1,"Decision tables and representations",29,33,"Topic 1 §1.2.1(c–d): decision tables, program, syntax and semantics",
            "Construct complete decision rules and distinguish syntax from semantics.",
            "A decision table lists condition stubs (conditions), condition entries per rule, action stubs (actions) and action entries per rule. Two independent Boolean conditions generate four combinations. Syntax concerns the permitted form of a statement; semantics concerns its meaning and behaviour.",
            new String[]{"Identify independent conditions", "Enumerate every combination and action", "Resolve conflicting cases and convert each rule into a test"},
            "A library lends a laptop only to registered learners without overdue equipment. Registration takes priority over overdue resolution when both conditions fail.",
            new String[]{"Registered / overdue", "Rule", "Action"},new String[][]{new String[]{"Yes / No", "1", "Loan approved"}, new String[]{"Yes / Yes", "2", "Resolve overdue"}, new String[]{"No / No", "3", "Register first"}, new String[]{"No / Yes", "4", "Register first"}},
            "Tables are compact and uncover missing combinations; they may obscure sequential execution compared with flowcharts. When two actions could apply, specify the priority. Natural language, structured representations and program code have different advantages.",
            "How many combinations arise from two independent Boolean conditions?",new String[]{"2", "4", "8"},1,"Each of two conditions has two values: 2 × 2 = 4.",
            "Original exam (8 marks): Define decision table and construct one with conditions registered and copy available. A copy is loaned only when both are true.",
            "Definition (2), four complete rules (4): yes/yes lend; yes/no wait list; no/yes register; no/no register and inform unavailable. Labels and consistent actions (2).","branch","book-loan","1 0\n"),
        new Unit("write-program",1,"From algorithm to a program",34,39,"Topic 1 §1.3: temperature conversion across BASIC, Pascal, C and C++",
            "Translate one specification into modern C and C++ and compare input/output notation.",
            "A high-level program makes an algorithm executable using the grammar of a particular language. Equivalent solutions may have different declarations, punctuation, statements and library calls. The specification and intended output should remain unchanged.",
            new String[]{"Write language-independent steps", "Map steps to declarations, input, assignment and output", "Compile and test using known results"},
            "Convert a nonnegative integer number of minutes into hours and leftover minutes. In C use scanf/printf; in C++ use std::cin/std::cout. Both calculate quotient and remainder.",
            new String[]{"Input", "Operation", "Output"},new String[][]{new String[]{"135", "135 / 60", "2 hours"}, new String[]{"135", "135 % 60", "15 minutes"}, new String[]{"60", "60 / 60, 60 % 60", "1 hour, 0 min"}},
            "Modern clarification: use int main(void) and <stdio.h> for C, int main() and <iostream> for C++, and check input. C is not a strict subset of C++; the historical syntax in the lecture slides is not always accepted by modern compilers. Languages are unambiguous when semantics are defined, but sequencing is sometimes clearer in a flowchart.",
            "What should remain the same when translating an algorithm into another language?",new String[]{"Punctuation", "Specification and intended behaviour", "File extension"},1,"Equivalent implementations solve the same problem; their syntax may differ.",
            "Original exam (6 marks): Distinguish algorithm, program, syntax and semantics; give a valid statement that can still compute an incorrect conversion.",
            "Definitions (4): solution steps, encoded executable instructions, grammatical form, meaning. Example (2): minutes×60 rather than minutes/60 is valid arithmetic but wrong for converting to hours.","pipeline","book-minutes","135\n"),
        new Unit("pseudocode-control",1,"Pseudocode, selection and repetition",40,56,"Topic 1 §1.4: IF, WHILE, DO/WHILE, REPEAT/UNTIL, FOR, GOTO and summary",
            "Use precise pseudocode and choose pre-test or post-test repetition; trace the stopping condition.",
            "Pseudocode expresses an algorithm using readable structured instructions without enforcing a compiler's grammar. Selection chooses a path, repetition repeats operations, and sequence orders statements. Use indentation and clear loop boundaries. Arbitrary GOTO makes many designs hard to inspect; prefer structured conditionals and loops.",
            new String[]{"Define initialization and the condition", "Execute body and update state", "Trace the last successful and first failed tests"},
            "A club starts with 500 points, which grow 20% each round. Find when the balance first exceeds 850. Set points=500, round=0; WHILE points≤850: increase round, multiply points by 1.2, print; ENDWHILE.",
            new String[]{"Round", "Before", "After"},new String[][]{new String[]{"1", "500", "600"}, new String[]{"2", "600", "720"}, new String[]{"3", "720", "864"}, new String[]{"Stop", "864>850", "3 rounds"}},
            "WHILE may run zero times. DO/WHILE runs at least once while a condition is true; REPEAT/UNTIL stops when its condition is true. FOR is useful for known iteration counts. A REPEAT counter initially zero, increased once each iteration, and stopped only at >10 runs eleven times. The book's interest and conversion examples illustrate these choices.",
            "Which loop can run zero times when its condition is initially false?",new String[]{"Pre-test while", "Do-while", "Repeat-until"},0,"while tests before executing the body.",
            "Original exam (10 marks): Write pseudocode for a pot initially 400 increasing by 100 per week until it first exceeds 650. Trace it and distinguish > from ≥.",
            "Initialization (2). while amount≤650: week=week+1; amount+=100; end while; print (4). Values 500,600,700→week 3 (2). > is strict; ≥ stops on equality (2).","loop","book-growth",""),
        new Unit("modular-topdown",2,"Procedural, modular and top-down design",57,65,"Topic 2 introduction and §§2.1–2.1.1: divide and conquer, modules and ripple effects",
            "Decompose a system into cohesive modules with defined interfaces.",
            "Procedural programming organises actions on data into procedures. Modular programming separates responsibilities into understandable units. Structured programming uses clear control structures and systematic decomposition. Top-down design starts with the whole problem and breaks it down to implementable components.",
            new String[]{"State the overall task", "Divide it until each module has one defined job", "Specify inputs, outputs and dependencies"},
            "A cafeteria receipt system separates reading quantity, calculating charge and displaying receipt. calculateCharge(quantity, unitPrice) receives both values, rather than secretly assuming a fixed price.",
            new String[]{"Module", "Input", "Output"},new String[][]{new String[]{"Read quantity", "External data", "Valid quantity"}, new String[]{"Calculate charge", "Quantity and price", "Charge"}, new String[]{"Display receipt", "Charge", "Printed receipt"}},
            "Modules enable staged development, independent tests, reuse, teamwork and local changes. A hard-coded shared assumption causes ripple effects when it is changed. Passing a list size or unit price as a parameter improves the contract.",
            "Which approach limits ripple effects when a list size changes?",new String[]{"Pass size as a parameter", "Duplicate size in every module", "Ignore the size"},0,"Explicit inputs prevent hidden dependencies on the old size.",
            "Original exam (8 marks): Define top-down design, draw a student results module hierarchy, and state two benefits of passing mark count as a parameter.",
            "Definition (2); hierarchy (3): main→read/validate, average, classify, display; benefit (3): variable-length reuse, independent testing, reduced change impact.","stack","book-modules",""),
        new Unit("module-testing",2,"Testing, debugging and bottom-up design",66,68,"Topic 2 §§2.1.2–2.1.3: module tests, error types, bottom-up design",
            "Distinguish syntax, logic and runtime failures and plan independent tests.",
            "Testing compares implemented behaviour with the specification. Debugging diagnoses and fixes the cause of a failure. A syntax failure is rejected by the language processor; logic errors can produce wrong results from valid code; runtime errors occur as execution proceeds. Bottom-up development begins with tested lower-level helpers and combines them into larger units.",
            new String[]{"Hand-trace expected behaviour", "Code and compile a module", "Test normal and boundary data before integration"},
            "Function minValue(a,b) should return the smaller input. Compare ordinary, equal and negative values; an accidental greater-value comparison compiles but fails.",
            new String[]{"Inputs", "Expected", "Case"},new String[][]{new String[]{"7,3", "3", "Normal"}, new String[]{"5,5", "5", "Equality"}, new String[]{"−4,2", "−4", "Negative"}},
            "Compilation is not proof of correctness. Test expected output for representative cases and boundaries, and investigate mismatches. Bottom-up builds from smaller helpers; top-down designs from overall needs. Combine both where useful.",
            "A valid compiled function minValue(7,3) returns 7. Which kind of defect?",new String[]{"Syntax", "Logic", "File extension"},1,"The program's behaviour violates the specification although syntax is valid.",
            "Original exam (6 marks): Define debugging, distinguish syntax and logic errors with examples, and outline four module-testing stages.",
            "Debugging diagnosis/repair (1); missing brace vs wrong comparison (2); hand trace, code, compile, run known test data (3).","pipeline","book-minimum",""),
        new Unit("bottomup-arrays",2,"Arrays, parameters and bottom-up design",69,79,"Topic 2 §2.1.3: class-average task, arrays, calls, identifiers, module specifications",
            "Design arrays and interfaces for grouped records and validate an external index before accessing storage.",
            "An array is an indexed collection of elements of one type. One-dimensional arrays are lists; two-dimensional arrays represent rows and columns; more dimensions can represent further indices. Functions communicate through parameters, returns or deliberate reference/pointer effects. Identifiers name program entities; variables have a declared type and scope.",
            new String[]{"Choose array sizes and initialize counts and sums", "Validate code and mark; convert code to index", "Compute average only for nonempty groups"},
            "Groups 1–3 receive records (1,60), (3,90), (1,80). Maintain count[3] and sum[3], using index=group−1. Group 2 has no data.",
            new String[]{"Group", "Count / sum", "Mean"},new String[][]{new String[]{"1", "2 / 140", "70.0"}, new String[]{"2", "0 / 0", "No scores"}, new String[]{"3", "1 / 90", "90.0"}},
            "A 1-based external code is not a valid internal index until validated and converted. A 3-element array has indices 0..2. An empty group causes a zero denominator, so handle it explicitly. Book examples link modules for initialization, reading, conversion and calculation; specify each contract.",
            "Group code 3 maps to which index in an array with three groups?",new String[]{"0", "2", "3"},1,"Index = code−1 = 2.",
            "Original exam (10 marks): Design bottom-up helpers to calculate means for (1,50),(2,70),(1,90); specify arrays, results and empty-class policy.",
            "Helper contracts (4): initialise, validate/convert, accumulate, calculate. Arrays/index (2). Means (2): both 70, counts 2 and 1. For count zero print no data (2).","array","book-groups",""),
        new Unit("stepwise-refinement",2,"Stepwise refinement and variable scope",80,93,"Topic 2 §2.1.4: refine modules, class averages and local/global variables",
            "Expand a module contract into statements and distinguish scope from data ownership.",
            "Stepwise refinement elaborates a general operation into increasingly precise steps until it can be implemented. Top-down decomposition defines responsibilities; refinement defines internal logic. A local variable belongs to its lexical scope. A declaration inside main in C/C++ is local to main; a file-scope declaration can have wider visibility.",
            new String[]{"Specify the module contract and data types", "Expand initialization, validated repetition and selection", "Hand-test normal, invalid and empty records"},
            "Process a record → validate group 1..3 and mark 0..100 → index=group−1 → increment count[index] → add mark to sum[index]. A record (4,75) is rejected before indexing.",
            new String[]{"Stage", "Valid (2,75)", "Invalid (4,75)"},new String[][]{new String[]{"Validate", "Accept", "Reject"}, new String[]{"Index", "1", "Not accessed"}, new String[]{"Update", "count+1, sum+75", "None"}},
            "Book references include Pascal, C and C++ listings and a worked sample. Correct modern design: local main variables are not accessible to other functions automatically. Use parameters, return values or deliberate references. Scope, lifetime and linkage are distinct. Real averages require floating division and a nonzero count.",
            "What must happen before deriving an array index from external group code?",new String[]{"Validate code", "Display output", "Divide by count"},0,"Validation prevents out-of-bounds indexing.",
            "Original exam (8 marks): Refine 'calculate a class average' into pseudocode using sum/count and explain local versus global variables.",
            "Contract/validation (2), IF count=0 THEN no data ELSE mean=real(sum)/count and print (4), local scope clarifies dependencies and prevents accidental interference (2).","stack","book-groups",""),
        new Unit("oop",2,"Encapsulation, inheritance and polymorphism",94,100,"Topic 2 §2.1.5: classes, encapsulation, inheritance, polymorphism and summary",
            "Explain OOP pillars and trace virtual dispatch through an interface.",
            "An object combines state and operations. Encapsulation protects valid state via a defined interface. Inheritance builds a derived type from a suitable base contract. Polymorphism supports different implementations of a common operation. C++ supports OOP, procedural programming and other styles.",
            new String[]{"Specify the common interface and invariant", "Implement concrete derived behaviours", "Call through the interface and trace dynamic dispatch"},
            "A Cargo interface exposes cost(kg). StandardCargo charges 3 per kg; ExpressCargo charges 5. Through a Cargo reference, call cost for 4 kg against each object.",
            new String[]{"Object", "Computation", "Result"},new String[][]{new String[]{"StandardCargo", "4×3", "12"}, new String[]{"ExpressCargo", "4×5", "20"}},
            "Encapsulation protects invariants; inheritance is appropriate for substitutable relationships, not every reuse problem. Composition is often preferable. In C++ virtual methods provide runtime polymorphism. A base used for polymorphic deletion needs a suitable virtual destructor. The notes illustrate transistor abstraction and Shape/Rectangle.",
            "Which concept selects different implementations through one virtual interface?",new String[]{"Polymorphism", "Preprocessing", "Array indexing"},0,"Dynamic dispatch selects the implementation matching the actual object.",
            "Original exam (9 marks): Define encapsulation, inheritance and polymorphism. Show how a general Fee interface and two fee implementations illustrate all three.",
            "Definitions (6); example (3): hidden state/public fee; derived StudentFee and StaffFee; virtual fee() executes matching concrete behaviour.","inherit","book-cargo",""),
        new Unit("language-levels",3,"Machine, assembly and high-level languages",101,114,"Topic 3 §§3.1–3.1.3: representation bases, instruction levels, translators and link/load",
            "Compare language levels, number bases and native compilation artifacts.",
            "Machine instructions are processor-specific bit patterns. Assembly uses symbolic mnemonics translated by an assembler. High-level notations express more abstract operations. A native C/C++ build typically compiles source to object code, links libraries and other objects, then loads the executable. An interpreter directly executes or evaluates another representation.",
            new String[]{"Identify representation level", "Identify translator and output artifact", "Trace compile, link, load and run"},
            "Decimal 13 equals binary 1101, octal 15 and hexadecimal D. An illustrative assembly algorithm loads values 3 and 4, adds them into a register and stores 7. Actual opcodes and registers depend on architecture.",
            new String[]{"Representation", "Example", "Meaning"},new String[][]{new String[]{"Binary", "1101", "8+4+1=13"}, new String[]{"Octal", "15", "8+5=13"}, new String[]{"Hex", "D", "13"}, new String[]{"High level", "int total=3+4;", "7"}},
            "Modern clarification: portability depends on the target and standard APIs. Java normally compiles to JVM bytecode rather than performing the same native linking workflow as C/C++. Interpreters may use JIT compilation, so performance claims are not universal. Assemblers translate mnemonics and symbolic operands to machine representation.",
            "What does a native linker do?",new String[]{"Converts decimal input", "Combines object files/libraries and resolves symbols", "Evaluates each source statement"},1,"A linker resolves references and combines needed objects into a linked artifact.",
            "Original exam (8 marks): Compare machine, assembly and high-level notation/portability and outline stages from C source to executing process.",
            "Comparison (4): binary processor-specific, symbolic assembly via assembler, abstract high-level source. Stages (4): write source, compile objects, link necessary code, load/execute.","pipeline","book-minutes","135\n"),
        new Unit("language-generations",3,"Third- and fourth-generation languages",115,116,"Topic 3 §3.1.4: 3GLs and 4GLs, queries and generation tools",
            "Contrast explicit procedural instructions and declarative/domain-oriented requests.",
            "Third-generation languages are high-level general-purpose notations with structured variables/operations. Fourth-generation language is a historical grouping for higher-level tools, often describing desired results in a domain without every processing step. The categories overlap. Query languages, report generators, spreadsheets and application generators are examples from the notes.",
            new String[]{"Specify required data or outcome", "Compare a programmatic loop with declarative selection", "Choose a language or tool suited to the task"},
            "Find all student names where score≥70. A C loop tests each record; SQL can request SELECT name FROM students WHERE score >= 70; the database chooses an execution plan.",
            new String[]{"Approach", "Writer specifies", "Engine handles"},new String[][]{new String[]{"C loop", "Iteration and condition", "Execution"}, new String[]{"SQL query", "Result relation", "Query plan"}, new String[]{"Report tool", "Grouping/layout", "Report generation"}},
            "SQL queries are typically declarative but some extensions are procedural. A modern general-purpose language may express high-level operations without a manually written loop. 3GL/4GL is a useful academic classification, not a quality or speed ranking.",
            "Which is primarily a declarative data-query language?",new String[]{"SQL", "Machine code", "C preprocessor"},0,"SQL describes the requested data; a database engine chooses a plan.",
            "Original exam (6 marks): Define 3GL and 4GL, give two examples of each and compare obtaining a filtered report.",
            "Definitions (2); examples (2): C/Pascal/FORTRAN and SQL/QBE/report generators; comparison (2): explicit loop/test vs declarative filtered data and presentation.","pipeline",null,null),
        new Unit("scalar-types",3,"Scalar data types and representation",117,123,"Topic 3 data types: integer ranges, real values, characters and Boolean",
            "Choose scalar types and reason about representation, arithmetic and conversion.",
            "Integer types represent whole values, floating-point types approximate real numbers, character types represent code units, and Boolean values encode truth. The type determines representable values and allowed operations. In C/C++ the standard gives constraints and relationships rather than a universal storage size.",
            new String[]{"Determine range, units and required precision", "Choose type, initialize and select operation", "Test boundaries, invalid conversions and overflow"},
            "Store attendance as int 12, weight as double 2.5, grade as char 'B' and a pass Boolean. Compare integer 7/2 with floating 7.0/2.",
            new String[]{"Expression", "Kind", "Result"},new String[][]{new String[]{"7 / 2", "Integer", "3"}, new String[]{"7.0 / 2", "Floating", "3.5"}, new String[]{"12 >= 10", "Logical", "true"}},
            "Modern clarification: int is not universally two bytes; use sizeof/standard limits. Unsigned includes zero and arithmetic wraps modulo its range. Java's usual integer primitives are signed except char. C99 provides _Bool and stdbool.h, C++ bool is built in. char is one addressable byte in C/C++, not necessarily one Unicode character. Finite floating precision causes rounding and can overflow or underflow.",
            "Which expression retains the fraction of 7 divided by 2?",new String[]{"7/2", "7.0/2", "(int)7/2"},1,"A floating operand induces floating-point division.",
            "Original exam (8 marks): Distinguish integer, real, character and Boolean with examples. Explain why storage size and real precision must not be assumed.",
            "Type examples (4): 42, 2.5, 'A', true. Reasoning (4): implementation sizes/limits, finite precision and rounding, deliberate range and precision choices.","memory","book-types",""),
        new Unit("identifiers-constants",3,"Identifiers, declaration syntax, constants and comments",124,139,"Topic 3 §§3.2–3.4: names, reserved words, syntax diagrams, constants and comments",
            "Write meaningful legal identifiers, typed declarations and symbolic constants; document program intent.",
            "An identifier names a variable, type, function, constant or another program entity. A declaration introduces the name and type. A literal value is written directly, whereas a symbolic constant has a name. Syntax diagrams represent grammar choices and repetitions. Comments document intent and are ignored as program instructions.",
            new String[]{"Choose a descriptive name that is not a keyword", "Declare compatible type and initialize", "Use named constants and comments for non-obvious assumptions"},
            "C/C++ declaration map: type → identifier → optional initializer → semicolon. const int feePerPage=50; int pages=6; int totalCost=pages*feePerPage;",
            new String[]{"Name", "Legal?", "Reason"},new String[][]{new String[]{"total_cost", "Yes", "Letters/underscore"}, new String[]{"2marks", "No", "Starts with digit"}, new String[]{"float", "No", "Keyword"}, new String[]{"total marks", "No", "Space"}},
            "C/C++ are case-sensitive; Pascal commonly is not. Leading underscores are permitted in C/C++ but some names are reserved, so avoid reserved patterns. Prefer typed const or constexpr as appropriate; #define is preprocessor substitution. Java uses final rather than C++ const. Modern C since C99 and C++ allow // and /* */ comments; Pascal commonly uses braces or (* *).",
            "Which declaration gives a nonmodifiable typed rate in C/C++?",new String[]{"int rate=20;", "const int rate=20;", "rate int=20;"},1,"const protects an initialized object from ordinary assignment.",
            "Original exam (10 marks): Define identifier, variable, literal and symbolic constant; classify number_1, 1number and while as names; explain two comment benefits.",
            "Definitions (4). Names (3): valid, invalid initial digit, invalid keyword. Comments (3): clarify purpose, units and non-obvious constraints; support maintenance.","memory","book-constants",""),
        new Unit("user-defined-types",3,"Type aliases, enumerations and subranges",140,144,"Topic 3 user-defined types: TYPE, typedef, enumerated values and subranges",
            "Distinguish type aliases from enumerations and enforce permitted ranges explicitly.",
            "A type alias provides another name for an existing type. An enumeration names finite categories; default C/C++ enumerator values normally start at zero unless explicitly assigned. A subrange limits a variable to a contiguous range in languages with that facility; C/C++ commonly use validation or an appropriate wrapper.",
            new String[]{"Identify domain and valid categories", "Choose alias or enum based on the design", "Validate external codes before conversion or indexing"},
            "enum Level { BEGINNER, INTERMEDIATE, ADVANCED }; default values 0,1,2. To use input codes 1..3, validate then subtract one. typedef unsigned int Count; is a synonym, not a distinct class.",
            new String[]{"Category", "Value", "Meaning"},new String[][]{new String[]{"BEGINNER", "0", "First"}, new String[]{"INTERMEDIATE", "1", "Second"}, new String[]{"ADVANCED", "2", "Third"}},
            "Modern clarification: Java supports enum classes but not C/C++ typedef. Pascal ordinals commonly begin at zero (Ord of first element), so do not assume differing starting numbers universally. C++ enum class limits accidental integer conversions; explicit validation is still needed for external data.",
            "What does typedef unsigned int Count; do?",new String[]{"Defines an alias", "Defines a function", "Creates an independent class"},0,"typedef names an existing type; it does not create a separate class.",
            "Original exam (8 marks): Distinguish alias, enumeration and subrange. Define a Status category for pending, accepted, rejected and explain external-code validation.",
            "Definitions (3); enum Status { PENDING, ACCEPTED, REJECTED } (2); default values 0..2, reject other codes before conversion/indexing (3).","array","book-enums",""),
        new Unit("instruction-sequence",3,"Instruction sequences and language notation",145,150,"Topic 3 §§3.4–3.4.1: sequence and input/assignment/output notation",
            "Translate input-process-output operations and distinguish assignment from comparison.",
            "A sequence executes operations in their specified order. Input acquires data, processing transforms it, assignment stores a result and output communicates it. Sequence is present inside every structured algorithm. C/C++ use = for assignment; Pascal uses :=; comparison notation differs.",
            new String[]{"Read and validate the input", "Calculate with named constants and store result", "Print with meaningful labels and units"},
            "Delivery allowance is 400 shillings/km. For 7 km input, allowance=7×400=2800. C scanf/printf and C++ stream operations express the same sequence.",
            new String[]{"Stage", "Data"},new String[][]{new String[]{"Input", "distance=7"}, new String[]{"Process", "7×400"}, new String[]{"Output", "2800 shillings"}},
            "Do not confuse assignment (=) with equality (==) in C/C++. Pascal read/write, BASIC INPUT/PRINT and Java input/console facilities express comparable operations. Currency may use integer minor units. A sequence must respect data dependencies: read before calculate, calculate before display.",
            "Which compares two values for equality in C/C++?",new String[]{"=", "==", ":="},1,"== compares; = assigns.",
            "Original exam (6 marks): Give input, assignment, output steps and manual result for paying 1200 shillings per hour for 5 hours.",
            "Input (1), symbolic rate (1), pay=hours×rate (2), output labelled amount (1), 6000 (1).","io","book-delivery","7\n"),
        new Unit("selection-logic",3,"Selection, relational and Boolean operations",151,162,"Topic 3 §3.4.2: IF, IF/ELSE, logical operators, truth tables, combined conditions and summary",
            "Use selection and logical combinations, test boundaries and justify each branch.",
            "A selection structure chooses operations according to a condition. Relational operators compare values. Boolean AND requires both operands true, OR requires at least one true, and NOT negates a Boolean. IF/ELSE chooses exactly one branch. switch supports suitable discrete choices.",
            new String[]{"Define base rule and extra conditions", "Build a complete truth table and decision flow", "Translate relational/logical tests; verify boundary and invalid cases"},
            "Allowance = 100 shillings/km, plus 25/km only if approved=1 AND distance>10. Distance 12 with approval produces 1500; without approval 1200; distance 10 receives no extra.",
            new String[]{"A, B", "A && B", "A || B"},new String[][]{new String[]{"0,0", "0", "0"}, new String[]{"0,1", "0", "1"}, new String[]{"1,0", "0", "1"}, new String[]{"1,1", "1", "1"}},
            "NOT reverses truth. C/C++ use &&, ||, ! with short-circuit AND/OR, and != for inequality. Pascal often uses AND/OR/NOT and <>. Validate 0/1 or Y/N input and distinguish assignment from equality. C++ can read bool using suitable stream formatting. Test exact boundary distance=10, both sides, approval status and invalid data. Repetition is addressed in Topic 1.",
            "With A=true and B=false, find A&&B and A||B.",new String[]{"false, true", "true, false", "true, true"},0,"AND requires both true; OR needs at least one true.",
            "Original exam (10 marks): Draw flowchart and C/C++ condition for extra benefit only if score≥75 AND attendance≥80. Provide truth table and explain edge score 75, attendance 79.",
            "Condition (2): score>=75 && attendance>=80. Flowchart (3): read→decision→add or no addition→output. Truth table (4): only true,true gives true. Boundary (1): attendance fails, no extra.","branch","book-allowance","12 1\n")
    };
    static Unit find(String id){for(Unit unit:UNITS)if(unit.id.equals(id))return unit;return null;}
    /** Links from existing foundation lesson IDs to relevant textbook foundations. */
    static String[] linksForLesson(String id){
        switch(id){
            case "meet-c":return new String[]{"language-levels", "write-program", "language-generations"};
            case "first-program":return new String[]{"write-program", "instruction-sequence", "identifiers-constants"};
            case "types":return new String[]{"scalar-types", "identifiers-constants"};
            case "input":return new String[]{"problem-analysis", "instruction-sequence", "write-program"};
            case "decisions":return new String[]{"decision-tables", "selection-logic", "algorithm-flow"};
            case "loops":return new String[]{"pseudocode-control", "algorithm-flow"};
            case "functions":return new String[]{"modular-topdown", "bottomup-arrays", "stepwise-refinement"};
            case "arrays":return new String[]{"bottomup-arrays", "stepwise-refinement", "user-defined-types"};
            case "pointers":return new String[]{"bottomup-arrays", "stepwise-refinement", "modular-topdown"};
            case "structs":return new String[]{"user-defined-types", "bottomup-arrays"};
            case "files":return new String[]{"problem-analysis", "module-testing"};
            case "debugging":return new String[]{"module-testing", "problem-analysis"};
            case "cpp-meet":return new String[]{"write-program", "language-levels", "oop"};
            case "cpp-streams":return new String[]{"write-program", "instruction-sequence"};
            case "cpp-types":return new String[]{"scalar-types", "identifiers-constants"};
            case "cpp-references":return new String[]{"bottomup-arrays", "stepwise-refinement", "modular-topdown"};
            case "cpp-classes":return new String[]{"oop", "user-defined-types"};
            case "cpp-containers":return new String[]{"bottomup-arrays", "user-defined-types"};
            case "cpp-algorithms":return new String[]{"algorithm-flow", "pseudocode-control", "module-testing"};
            case "cpp-inheritance":return new String[]{"oop"};
            case "cpp-raii":return new String[]{"oop", "module-testing", "stepwise-refinement"};
            case "cpp-templates":return new String[]{"scalar-types", "modular-topdown", "oop"};
            case "cpp-interop":return new String[]{"language-levels", "modular-topdown"};
            default:return new String[0];
        }
    }
}
