package com.zamcan.codelab;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Study objectives, worked state tables, and original exam-style practice linked to stable
 * lesson IDs. These enrich the existing beats without changing stored beat or answer indexes.
 */
final class CourseGuide {
    final String objective;
    final String[] flow;
    final String[] headers;
    final String[][] rows;
    final String takeaway;
    final String examPrompt;
    /** Null for written explanations: only deterministic short answers are similarity-checked. */
    final String expected;
    final String solution;

    private CourseGuide(String objective, String[] flow, String[] headers, String[][] rows,
            String takeaway, String examPrompt, String expected, String solution) {
        this.objective = objective;
        this.flow = flow;
        this.headers = headers;
        this.rows = rows;
        this.takeaway = takeaway;
        this.examPrompt = examPrompt;
        this.expected = expected;
        this.solution = solution;
    }

    private static final Map<String, CourseGuide> GUIDES = new LinkedHashMap<>();
    static CourseGuide forLesson(String id) { return GUIDES.get(id); }

    private static void add(String id, String objective, String flow, String headers, String[] rows,
            String takeaway, String examPrompt, String expected, String solution) {
        String[][] cells = new String[rows.length][];
        for (int i = 0; i < rows.length; i++) cells[i] = rows[i].split("\\|", -1);
        GUIDES.put(id, new CourseGuide(objective, flow.split("\\|", -1), headers.split("\\|", -1),
                cells, takeaway, examPrompt, expected, solution));
    }

    static {
        add("meet-c", "Distinguish source, compilation, linking and execution; identify the stage that reports an error.",
                "Write source|Compile and link|Run the executable", "Stage|Result",
                new String[]{"Source|01-meet-c.c contains main and printf", "Compile|Object code and symbol references", "Link|Resolve printf using the C library", "Execute|Hello, CodeLab!"},
                "Editing source alone does not change an already built program. Build again, then run.",
                "A program contains a valid call to a declared function, but no definition can be found. Identify the failing build stage and explain why. (4 marks)",
                null, "Linking (1 mark). The declaration allows compilation (1), but the linker needs the function definition or library (1). Supply it and link again (1).");
        add("first-program", "Explain the role of the header, main, statements and newline escapes; predict the exact printed lines.",
                "Enter main|Execute statements in order|Return exit status", "Statement|Observable effect",
                new String[]{"First printf|C was created at Bell Labs.", "Newline escape|Move to the next output line", "Second printf|It is still used in operating systems today.", "return 0|Signal normal completion"},
                "A newline in output is different from a semicolon in source. Neither is automatically supplied by printf.",
                "What is printed by printf(\"A\"); printf(\"B\\n\"); ? Enter the exact visible text (ignore the final newline). (2 marks)",
                "AB", "The answer is AB. The first call leaves the cursor immediately after A (1 mark); the second writes B before its newline (1).");
        add("types", "Choose types and format specifiers; explain integer division and why target-specific sizes differ.",
                "Declare typed objects|Evaluate / format values|Inspect output", "Name|Type|Value",
                new String[]{"lessons|int|10", "hours|double|2.5", "grade|char|'A'", "sizeof(int)|size_t|4 on this target"},
                "The object type determines what is stored; a printf conversion tells the library how to display it.",
                "Evaluate the C expression 9 / 4, where both literals are int. Enter only the result. (3 marks)",
                "2", "2 (1 mark). Both operands are integers (1), so division truncates towards zero rather than retaining 2.25 (1).");
        add("input", "Trace successful and failed input; validate a conversion before using the resulting value.",
                "Prompt for a count|Check scanf's result|Double or report failure", "Input / event|State|Next action",
                new String[]{"Before reading|count = 0|Prompt", "21 entered|count = 21, return 1|Compute", "Valid branch|21 * 2 = 42|Print Double: 42", "Letters entered|return 0|Print Invalid input and exit"},
                "The result of scanf is a conversion count, not the number the user typed.",
                "The user enters 13 into the bundled program. Enter only the integer printed after Double:. (3 marks)",
                "26", "26 (1 mark). scanf succeeds and stores 13 (1); 13 * 2 produces 26 (1).");
        add("decisions", "Trace a chain of conditional statements, including exact boundaries and invalid input.",
                "Reject invalid score|Test the pass boundary|Print one outcome", "Test for score = 72|Result|Action",
                new String[]{"score < 0|false|Continue", "score > 100|false|Continue", "score >= 50|true|Print Pass", "else|not reached|No output"},
                "An else-if chain checks from top to bottom; after one condition succeeds, later branches are skipped.",
                "Change score to 49 in the bundled program. Enter the exact line that is printed. (3 marks)",
                "Keep practicing", "Keep practicing (1 mark). 49 is within 0 to 100 (1) but below 50, so the final else executes (1).");
        add("loops", "Use a trace table to follow iteration, accumulation and termination; spot off-by-one errors.",
                "Initialize i and total|Test i <= 5, add and print|Increment, repeat until false", "i|Total before|Total after",
                new String[]{"1|0|1", "2|1|3", "3|3|6", "4|6|10", "5|10|15", "6|15|15 (stop)"},
                "At i = 6 the condition is false, so neither addition nor printing executes. The final total is 15.",
                "Change the condition to i < 4. Enter the final total (not the full output). Then explain the last iteration to yourself. (4 marks)",
                "6", "6 (1 mark). The three iterations add 1, 2 and 3 (2). At i = 4, i < 4 is false and the loop stops without adding 4 (1).");
        add("functions", "Trace argument passing, local parameters and the returned value through a function call.",
                "Call function with arguments|Evaluate parameters and body|Return value to caller", "Call|Parameters|Returned",
                new String[]{"square(6)|value = 6|36", "maximum(12,27)|a = 12, b = 27|27", "printf|Uses each result|36 then 27"},
                "The caller receives a returned result. Parameters passed by value are separate local objects.",
                "Evaluate maximum(square(3), 8) with the same functions. Enter only the result. (4 marks)",
                "9", "9 (1 mark). square(3) returns 9 (1). maximum receives 9 and 8 (1) and returns 9 because 9 > 8 (1).");
        add("arrays", "Trace array indexing and summing; compute a mean and locate the last legal index.",
                "Start at index 0|Visit each valid element|Compute result then stop", "i|marks[i]|Running total",
                new String[]{"0|70|70", "1|80|150", "2|90|240", "3|not accessed|240 (stop)"},
                "The mean is 240 / 3 = 80.0. Three elements occupy indexes 0, 1 and 2; index 3 is out of bounds.",
                "For int marks[] = {10, 20, 30, 40}, enter the last valid index. (3 marks)",
                "3", "3 (1 mark). There are four elements (1); zero-based indexing means the last index is count - 1 (1).");
        add("pointers", "Distinguish an address from the object at that address; trace a swap using dereferences.",
                "Take addresses with &|Follow addresses with *|Assign through dereferences", "Step|left|right",
                new String[]{"Initial|3|7", "temporary = *a|3|7", "*a = *b|7|7", "*b = temporary|7|3"},
                "The temporary retains the original left value long enough to copy it right. The pointer stores an address, not a second int value.",
                "With int x = 4; int *p = &x; *p += 3; what is x now? Enter only the integer. (3 marks)",
                "7", "7 (1 mark). p stores x's address (1); writing through *p changes x itself (1).");
        add("structs", "Represent a record with named members; access individual fields and records in an array.",
                "Declare record fields|Initialize each member|Access by record and member", "Expression|Value",
                new String[]{"student.id|1", "student.score|82.5", "team[0].id|2", "team[1].id|3", "team[1].score|91.5"},
                "A structure has named fields, not just a list of identical elements. The compiler may insert padding between members.",
                "For the bundled team array, enter the value of team[0].score (one decimal place). (3 marks)",
                "74.0", "74.0 (1 mark). Index 0 selects the first Student (1); its score member was initialized to 74.0 (1).");
        add("files", "Design a checked file-writing sequence and distinguish opening, writing and closing failures.",
                "Open and validate|Write and check result|Close and report status", "Stage|Successful path|Failure response",
                new String[]{"fopen|Non-null FILE pointer|Report and return 1", "fprintf|Nonnegative result|Report, close, return 1", "fclose|0|Report and return 1", "After checks|Record saved|Not reached on failure"},
                "Do not report success solely because fopen returned a pointer. A write or a buffered close may fail too.",
                "Explain why both fprintf and fclose must be checked before reporting a saved record. (4 marks)",
                null, "Writing can fail (1); data may still be buffered (1); close may report a flush failure (1); only report success after all required operations succeed (1).");
        add("debugging", "Trace a candidate algorithm and choose normal, boundary and negative-value tests.",
                "State the specification|Trace representative inputs|Compare actual with expected", "i / state|value|best",
                new String[]{"Initialize|4|4", "1|1|4", "2|9|9", "Return|--|9"},
                "Initialize from the first element rather than zero. Otherwise an array of negative numbers can return a value not in the array.",
                "For values {-8, -3, -5} and count 3, enter the value returned by largest. (4 marks)",
                "-3", "-3 (1 mark). Initialize best to -8 (1), replace it with -3 (1), and leave it unchanged when comparing -5 (1).");

        add("cpp-meet", "Describe how C++ combines compiled execution with library types and multiple programming styles.",
                "Create a typed string|Insert text into a stream|Run compiled code", "Expression|Effect",
                new String[]{"std::string language|Stores C++", "std::cout << \"Hello from \"|Writes prefix", "<< language|Writes C++", "<< '\\n'|Ends the line"},
                "std::string and stream operations are library types and functions. C++ is compiled; it is not restricted to object-oriented programming.",
                "Describe two ways modern C++ extends the programming styles available in C. (4 marks)",
                null, "Classes encapsulate state and behaviour (2 marks); templates support generic, type-checked algorithms (2). Other accurate examples, such as RAII, may also earn credit.");
        add("cpp-streams", "Trace insertion and extraction; explain how a stream indicates invalid input.",
                "Write a prompt|Read into a typed variable|Check stream then respond", "Input / event|State|Output",
                new String[]{"Initial|lessons = 0|Lessons:", "12 entered|Extraction succeeds|You have 12 lessons", "Letters entered|Stream failure|No number supplied"},
                "The expression std::cin >> lessons attempts conversion and returns a stream whose state can be checked.",
                "Enter the exact text following the prompt when 5 is supplied to the bundled program. (3 marks)",
                "You have 5 lessons", "You have 5 lessons (1 mark). Extraction stores 5 (1), and cout inserts the number between the two string fragments (1).");
        add("cpp-types", "Trace brace initialization, const and auto deduction through a typed expression.",
                "Initialize objects|Deduce result type|Print computed value", "Name|Type|Value",
                new String[]{"days|const int|7", "hours|double|1.5", "total|double (auto)|10.5"},
                "auto deduces a static type from the initializer; it does not make a variable change type at runtime.",
                "If hours is initialized to 2.5 instead, enter the new output. (3 marks)",
                "17.5", "17.5 (1 mark). The int days is converted when multiplied by a double (1), and auto deduces double for 7 * 2.5 (1).");
        add("cpp-references", "Distinguish aliases from copied parameters, and trace reads through const references.",
                "Bind a reference to an object|Change the object through the alias|Return to the caller", "Point|Object / value",
                new String[]{"Before call|count = 2", "increment(int& value)|value aliases count", "++value|count = 3", "length(\"CodeLab\")|size = 7"},
                "A reference parameter can modify the caller's object. A const reference can avoid copying while preventing modification through that reference.",
                "Change the starting count to 8 and call increment(count) twice. Enter count after those calls. (3 marks)",
                "10", "10 (1 mark). Each call refers to the same caller object (1), incrementing 8 to 9 and then to 10 (1).");
        add("cpp-classes", "Use encapsulation to explain a class invariant and trace state changes through public operations.",
                "Construct valid state|Perform checked public operation|Observe valid state", "Step|value",
                new String[]{"Construct Counter|0", "First increment|1", "Second increment|2", "get() const|2 (unchanged)"},
                "Counter keeps value private and limits it to 100. Callers use methods rather than bypassing the rule.",
                "A Counter begins at 0. After 101 calls to increment(), enter its value. (3 marks)",
                "100", "100 (1 mark). The first 100 calls increment the value (1); once value reaches 100, the guard value < 100 rejects the remaining call (1).");
        add("cpp-containers", "Trace changes in vector size and elements; compute a total and distinguish indexing from capacity.",
                "Create elements|Append a score|Traverse and aggregate", "Operation|Scores / result",
                new String[]{"Initialization|70, 80 (size 2)", "push_back(90)|70, 80, 90 (size 3)", "Range-for|total = 70 + 80 + 90 = 240", "Division and at(2)|80 then 90"},
                "size() counts elements; at() checks bounds and throws when the requested index is invalid.",
                "For vector<int> v{4, 7}; v.push_back(9); what is v.size()? Enter only the size. (3 marks)",
                "3", "3 (1 mark). The initializer creates two elements (1); push_back appends one (1).");
        add("cpp-algorithms", "Read half-open iterator ranges and trace standard sorting and searching operations.",
                "Describe the half-open range|Sort the elements|Find a value and check end", "Operation|Result",
                new String[]{"Initial|9, 2, 5", "std::sort(begin,end)|2, 5, 9", "std::find(..., 5)|Iterator to second element", "found != end|true; dereference gives 5"},
                "end() is one past the last element. Never dereference it; compare a search result with end first.",
                "After sorting vector<int>{6, 1, 4}, enter the elements in order separated by single spaces. (3 marks)",
                "1 4 6", "1 4 6 (1 mark). std::sort orders the whole half-open range (1); the default comparison is ascending (1).");
        add("cpp-inheritance", "Explain an abstract interface and predict dynamic dispatch via a base reference.",
                "Construct derived object|Bind to base interface|Dispatch virtual call", "Action|Actual state / result",
                new String[]{"Rectangle{3,4}|width = 3; height = 4", "const Shape& shape|Refers to Rectangle", "shape.area()|Calls Rectangle::area", "width * height|12"},
                "A virtual call through a reference uses the dynamic object type. An abstract Shape cannot itself be instantiated.",
                "With a Rectangle{5, 2}, what does shape.area() return through the same base reference? Enter only the number. (3 marks)",
                "10", "10 (1 mark). The reference still denotes a Rectangle (1), so its virtual implementation returns 5 * 2 (1).");
        add("cpp-raii", "Trace ownership and destruction; explain how RAII handles normal and exceptional exits.",
                "Acquire an owned resource|Use while object is alive|Release when scope ends", "Lifetime event|Resource",
                new String[]{"make_unique<int>(42)|Unique owner of a heap int", "vector{1,2,3}|Container owns element storage", "During scope|*value = 42; size = 3", "Exit scope|vector then unique_ptr destroyed"},
                "Local objects are destroyed in reverse construction order. With RAII, the destructor releases the resource even during exception unwinding.",
                "Explain how unique_ptr and vector help prevent resource leaks if main exits early. (4 marks)",
                null, "Each object owns its resource (1 mark each); leaving scope calls the destructors (1); those destructors release resources automatically (1).");
        add("cpp-templates", "Trace template type deduction and explain why the chosen operations must be valid for that type.",
                "Infer or supply T|Instantiate valid typed body|Return the larger operand", "Call|T|Result",
                new String[]{"larger(3,7)|int|7", "larger<string>(Ada,Bjarne)|std::string|Bjarne"},
                "The same source pattern is instantiated for the selected T. The operator > must be valid for operands of that type.",
                "Evaluate larger(2.5, 4.5). Enter the result as a decimal. (3 marks)",
                "4.5", "4.5 (1 mark). Both arguments are double, so T is double (1); the comparison returns the larger second argument (1).");
        add("cpp-interop", "Explain a C-compatible interface and trace calls across a simple language boundary.",
                "Declare a C-linkage function|Pass plain arguments|Return result to C++ caller", "Call|Arguments|Returned",
                new String[]{"c_add(20,22)|20 and 22|42", "std::cout|42|Print 42", "c_add(1,2)|1 and 2|3", "std::printf|3|Print 3"},
                "extern \"C\" specifies language linkage. It does not make arbitrary C++ objects, exceptions or overloaded functions a C API.",
                "Why prefer simple data and explicit error results at a C/C++ boundary? (4 marks)",
                null, "The languages need a compatible calling interface (1); C cannot represent every C++ class or overload (1); explicit status avoids throwing across the interface (1); plain data simplifies ownership and lifetime agreements (1).");
    }
}
