# Desktop lesson review

The previous reading pane put the entire explanation, challenge and a two-choice quiz on one scrolling surface. Choosing a response graded it immediately. The course count assumed exactly ten lessons per track and the pane had no sound, text size or motion preferences.

The desktop layout keeps the compiler and console beside the lesson. The learner can edit a program at any stage. Local lesson history remains separate from certification.

| Reference state | Desktop implementation | Verification |
| --- | --- | --- |
| Lesson introduction | A short objective and five accessible stage controls in the reading pane. The library and language buttons keep their current state. | Check both themes at standard and large reading sizes. |
| Progressive explanation | Read the existing lesson, then trace the starter program in a two-row table. Revisit a reached stage without losing a draft. | The smoke test checks a trace table. |
| Transition | Each trace relates an expression to its value. The Try it exercise follows it. | Compare each table with its unedited starter program. |
| Multiple choice | Four choices, visible selection and a separate Check action. The answer order depends on the current lesson. | The first lesson test checks choice count and grading. |
| Fill in the blank | Predict changes the sentence as options are selected. Selecting the same option again clears it. | Check stays disabled without a selection. |
| Feedback | A status region explains each checked answer. A mistake allows a retry. | Verify an incorrect prediction followed by a correct answer. |
| Completion | Review shows correct responses divided by checked attempts and the actual time spent with the lesson visible. | The scripted retry yields two correct attempts out of three. |
| Continuity | The current item, reached stage, results and drafts live in this OS profile. The next item is named on Review. | The smoke test reloads at the knowledge check and opens the next lesson. |

These checkpoints apply to the 20 starter lessons. Examples and projects remain separate practice items. The complete 32-topic syllabus, additional lesson modules and an authenticated final exam still require separate work. A local progress mark does not award a certificate.
