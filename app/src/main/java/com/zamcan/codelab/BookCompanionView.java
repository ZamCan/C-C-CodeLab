package com.zamcan.codelab;

import android.content.Context;
import android.graphics.Typeface;
import android.text.InputFilter;
import android.text.SpannableString;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Readable, independently navigable academic study companion. No additional progression gates. */
final class BookCompanionView extends FrameLayout {
    interface Compiler {
        void run(String asset, boolean cpp, String prediction, String sampleInput);
    }

    private final boolean light;
    private boolean cpp;
    private final Runnable close;
    private final Compiler compiler;
    private final LinearLayout canvas;
    private final ScrollView scroll;
    private final LinearLayout navigation;
    private final TextView heading;
    private AcademicBook.Unit selected;
    private final java.util.Set<String> celebratedUnits=new java.util.HashSet<>();

    BookCompanionView(Context context, boolean light, boolean cpp, Runnable close, Compiler compiler) {
        this(context, light, cpp, close, compiler, null);
    }

    BookCompanionView(Context context, boolean light, boolean cpp, Runnable close, Compiler compiler, String initialUnitId) {
        super(context);
        this.light = light;
        this.cpp = cpp;
        this.close = close;
        this.compiler = compiler;
        setBackgroundColor(Design.bg(light));
        setOnApplyWindowInsetsListener((v, insets) -> {
            setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });

        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        addView(column, new LayoutParams(-1, -1));

        LinearLayout bar = new LinearLayout(context);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(12),dp(8),dp(12),dp(8));
        Button exit = Design.quiet(context,light,"Back");
        exit.setMinWidth(0);
        exit.setContentDescription("Return to previous course screen");
        exit.setOnClickListener(v -> close.run());
        bar.addView(exit, new LinearLayout.LayoutParams(dp(72),-2));
        heading = Design.text(context,"Textbook companion",16,Design.ink(light),true);
        heading.setGravity(Gravity.CENTER);
        heading.setPadding(dp(8),0,dp(8),0);
        bar.addView(heading, new LinearLayout.LayoutParams(0,-2,1));
        Button contents = Design.quiet(context,light,"Contents");
        contents.setMinWidth(0);
        contents.setOnClickListener(v -> showIndex());
        bar.addView(contents, new LinearLayout.LayoutParams(dp(96),-2));
        column.addView(bar, new LinearLayout.LayoutParams(-1,-2));

        scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        column.addView(scroll, new LinearLayout.LayoutParams(-1,0,1));
        canvas = new LinearLayout(context);
        canvas.setOrientation(LinearLayout.VERTICAL);
        canvas.setPadding(dp(18),dp(8),dp(18),dp(20));
        scroll.addView(canvas, new ScrollView.LayoutParams(-1,-2));

        navigation = new LinearLayout(context);
        navigation.setGravity(Gravity.CENTER_VERTICAL);
        navigation.setPadding(dp(14),dp(8),dp(14),dp(12));
        column.addView(navigation,new LinearLayout.LayoutParams(-1,-2));

        AcademicBook.Unit unit = AcademicBook.find(initialUnitId);
        if (unit == null) showIndex(); else showUnit(unit);
    }

    String currentUnitId() { return selected == null ? null : selected.id; }
    boolean currentLanguageCpp() { return cpp; }

    private void showIndex() {
        selected = null;
        heading.setText("Textbook companion");
        canvas.removeAllViews();
        navigation.setVisibility(GONE);
        eyebrow(canvas,"YEAR 1 \u00B7 SEMESTER 1");
        title(canvas, AcademicBook.TITLE, 25);
        prose(canvas, AcademicBook.AUTHOR + " \u00B7 " + AcademicBook.EDITION, 14, true);
        LinearLayout overview = card();
        title(overview, "Study by chapter", 18);
        prose(overview, "Original CodeLab lessons cover the three topics of your 163-page academic reference. Read definitions and methods, work through a visual trace, run the actual code where applicable, and revise with exam-style questions and marking guides.", 15, false);
        prose(overview, "The book is the academic reference, not a bundled reproduction. Page references use its printed PDF pages. Notes identify modern C/C++ corrections where the historical material differs from current language rules.", 13, true);
        canvas.addView(overview);
        for (int chapter=1;chapter<=AcademicBook.CHAPTERS.length;chapter++) {
            eyebrow(canvas,"TOPIC "+chapter);
            title(canvas,AcademicBook.CHAPTERS[chapter-1],19);
            for (AcademicBook.Unit unit:AcademicBook.UNITS) {
                if (unit.chapter != chapter) continue;
                Button item = Design.ghost(getContext(),light,
                        unit.title+"\nPDF pp. "+unit.firstPage+"-"+unit.lastPage+"  \u203A");
                item.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
                item.setTextSize(15);
                item.setMinWidth(0);
                item.setPadding(dp(14),dp(12),dp(14),dp(12));
                item.setOnClickListener(v -> showUnit(unit));
                LinearLayout.LayoutParams margin = new LinearLayout.LayoutParams(-1,-2);
                margin.bottomMargin=dp(9);
                canvas.addView(item,margin);
            }
        }
        scroll.post(() -> scroll.scrollTo(0,0));
        configureClicks();
    }

    private void showUnit(AcademicBook.Unit unit) {
        selected=unit;
        heading.setText("Topic "+unit.chapter);
        canvas.removeAllViews();
        eyebrow(canvas,"ACADEMIC STUDY \u00B7 "+unit.chapter);
        title(canvas,unit.title,24);
        prose(canvas, unit.reference(), 13, true);
        LinearLayout objective=card();
        eyebrow(objective,"Learning objective");
        prose(objective,unit.objective,16,false);
        canvas.addView(objective);
        LinearLayout definition=card();
        eyebrow(definition,"Definition and explanation");
        prose(definition,unit.definition,16,false);
        canvas.addView(definition);
        LinearLayout method=card();
        eyebrow(method,"Method \u00B7 Step by step");
        for(int i=0;i<unit.method.length;i++){
            TextView step=Design.text(getContext(),(i+1)+". "+unit.method[i],15,Design.ink(light),true);
            step.setPadding(dp(11),dp(10),dp(11),dp(10));
            step.setBackground(Design.outlined(getContext(),Design.surfaceHigh(light),9,Design.line(light)));
            method.addView(step,new LinearLayout.LayoutParams(-1,-2));
            if(i<unit.method.length-1){
                TextView down=Design.text(getContext(),"\u2193",17,Design.accent(getContext(),light),true);
                down.setGravity(Gravity.CENTER);
                down.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                method.addView(down,new LinearLayout.LayoutParams(-1,dp(23)));
            }
        }
        canvas.addView(method);

        LinearLayout worked=card();
        eyebrow(worked,"Worked example");
        prose(worked,unit.example,15,false);
        if (unit.art != null) {
            ConceptArt art=new ConceptArt(getContext(),light);
            art.setArt(unit.art);
            worked.addView(art,new LinearLayout.LayoutParams(-1,-2));
            TextView caption=Design.text(getContext(),"Concept illustration",12,Design.muted(light),true);
            caption.setPadding(0,dp(5),0,dp(10));
            worked.addView(caption);
        }
        if ("algorithm-flow".equals(unit.id)) {
            addActualFlowchart(worked);
        }
        tableRow(worked, unit.headers,true,0);
        for(int i=0;i<unit.rows.length;i++)tableRow(worked,unit.rows[i],false,i);
        canvas.addView(worked);

        LinearLayout notes=card();
        eyebrow(notes,"Reasoning and modern language notes");
        prose(notes,unit.takeaway,15,false);
        canvas.addView(notes);
        addCodePractice(unit);
        addKnowledgeCheck(unit);
        addExam(unit);
        addReference(unit);

        int index=0;
        while(index<AcademicBook.UNITS.length&&AcademicBook.UNITS[index]!=unit)index++;
        final int position=index;
        navigation.removeAllViews();
        navigation.setVisibility(VISIBLE);
        Button previous=Design.quiet(getContext(),light,"Previous");
        previous.setMinWidth(0);
        previous.setEnabled(index>0);
        previous.setOnClickListener(v -> showUnit(AcademicBook.UNITS[position-1]));
        navigation.addView(previous,new LinearLayout.LayoutParams(0,-2,1));
        TextView counter=Design.text(getContext(),(index+1)+"/"+AcademicBook.UNITS.length,13,Design.muted(light),true);
        counter.setGravity(Gravity.CENTER);
        navigation.addView(counter,new LinearLayout.LayoutParams(dp(52),-2));
        Button next=Design.primary(getContext(),light,index+1==AcademicBook.UNITS.length?"Contents":"Next");
        next.setMinWidth(0);
        next.setOnClickListener(v -> {
            if(position+1<AcademicBook.UNITS.length)showUnit(AcademicBook.UNITS[position+1]);
            else showIndex();
        });
        navigation.addView(next,new LinearLayout.LayoutParams(0,-2,1));
        scroll.post(() -> scroll.scrollTo(0,0));
        configureClicks();
    }

    /** Actual flowchart symbols for the worked score-classification problem. */
    private void addActualFlowchart(LinearLayout parent) {
        eyebrow(parent,"Flowchart \u00B7 score classification");
        View diagram=new ScoreFlowDiagram(getContext(),light);
        parent.addView(diagram,new LinearLayout.LayoutParams(-1,-2));
        prose(parent,"Oval: start/stop. Parallelogram: input/output. Diamond: decision. Arrows and branch labels indicate the path. All three outcomes join at Stop.",13,true);
    }

    private static final class ScoreFlowDiagram extends View {
        private final boolean light;
        private final android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Paint lettering=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        ScoreFlowDiagram(Context context,boolean light){
            super(context);this.light=light;
            setContentDescription("Flowchart: start; read score; if outside zero to one hundred report invalid, otherwise test score at least fifty. Yes prints Pass, no prints Fail. All paths terminate.");
            lettering.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
            lettering.setTextAlign(android.graphics.Paint.Align.CENTER);
        }
        @Override protected void onMeasure(int width,int height){
            setMeasuredDimension(MeasureSpec.getSize(width),resolveSize(Design.dp(getContext(),350),height));
        }
        private int accent(){return Design.accent(getContext(),light);}
        @Override protected void onDraw(android.graphics.Canvas canvas){
            super.onDraw(canvas);
            float scale=Math.min(getWidth()/320f,getHeight()/350f);
            if(scale<=0)return;
            canvas.save();
            canvas.translate((getWidth()-320*scale)/2,(getHeight()-350*scale)/2);
            canvas.scale(scale,scale);
            oval(canvas,160,20,96,28,"START");
            arrow(canvas,160,34,160,47);
            io(canvas,160,65,130,35,"Read score");
            arrow(canvas,160,83,160,89);
            diamond(canvas,160,114,120,50,"0\u2264score\u2264100?");
            line(canvas,100,114,38,114); arrow(canvas,38,114,38,145);
            label(canvas,"NO",71,106,false);
            io(canvas,38,161,71,32,"Invalid");
            arrow(canvas,160,139,160,166);
            label(canvas,"YES",181,154,false);
            diamond(canvas,160,191,120,50,"score\u226550?");
            line(canvas,100,191,94,191); arrow(canvas,94,191,94,229);
            label(canvas,"YES",74,208,false);
            line(canvas,220,191,248,191); arrow(canvas,248,191,248,229);
            label(canvas,"NO",247,183,false);
            io(canvas,94,247,78,35,"Pass");
            io(canvas,248,247,78,35,"Fail");
            line(canvas,38,177,38,292);line(canvas,38,292,160,292);
            line(canvas,94,265,94,292);
            line(canvas,248,265,248,292);line(canvas,248,292,160,292);
            arrow(canvas,160,292,160,310);
            oval(canvas,160,325,96,30,"STOP");
            canvas.restore();
        }
        private void oval(android.graphics.Canvas c,float x,float y,float w,float h,String value){
            android.graphics.RectF r=new android.graphics.RectF(x-w/2,y-h/2,x+w/2,y+h/2);
            paint.setStyle(android.graphics.Paint.Style.FILL);paint.setColor(Design.accentSoft(light));c.drawOval(r,paint);
            paint.setStyle(android.graphics.Paint.Style.STROKE);paint.setStrokeWidth(1.4f);paint.setColor(accent());c.drawOval(r,paint);
            label(c,value,x,y+4,true);
        }
        private void io(android.graphics.Canvas c,float x,float y,float w,float h,String value){
            android.graphics.Path path=new android.graphics.Path();
            path.moveTo(x-w/2+12,y-h/2);path.lineTo(x+w/2,y-h/2);
            path.lineTo(x+w/2-12,y+h/2);path.lineTo(x-w/2,y+h/2);path.close();
            shape(c,path);label(c,value,x,y+4,true);
        }
        private void diamond(android.graphics.Canvas c,float x,float y,float w,float h,String value){
            android.graphics.Path path=new android.graphics.Path();
            path.moveTo(x,y-h/2);path.lineTo(x+w/2,y);path.lineTo(x,y+h/2);path.lineTo(x-w/2,y);path.close();
            shape(c,path);label(c,value,x,y+4,true);
        }
        private void shape(android.graphics.Canvas c,android.graphics.Path p){
            paint.setStyle(android.graphics.Paint.Style.FILL);paint.setColor(Design.surfaceHigh(light));c.drawPath(p,paint);
            paint.setStyle(android.graphics.Paint.Style.STROKE);paint.setStrokeWidth(1.5f);paint.setColor(accent());c.drawPath(p,paint);
        }
        private void label(android.graphics.Canvas c,String s,float x,float y,boolean normal){
            lettering.setColor(normal?Design.ink(light):accent());
            lettering.setTextSize(normal?11.5f:10f);c.drawText(s,x,y,lettering);
        }
        private void line(android.graphics.Canvas c,float x1,float y1,float x2,float y2){
            paint.setStyle(android.graphics.Paint.Style.STROKE);paint.setStrokeWidth(1.6f);paint.setColor(accent());c.drawLine(x1,y1,x2,y2,paint);
        }
        private void arrow(android.graphics.Canvas c,float x1,float y1,float x2,float y2){
            line(c,x1,y1,x2,y2);
            double a=Math.atan2(y2-y1,x2-x1);
            android.graphics.Path p=new android.graphics.Path();p.moveTo(x2,y2);
            p.lineTo(x2-(float)Math.cos(a-.50)*6,y2-(float)Math.sin(a-.50)*6);
            p.lineTo(x2-(float)Math.cos(a+.50)*6,y2-(float)Math.sin(a+.50)*6);
            p.close();paint.setStyle(android.graphics.Paint.Style.FILL);paint.setColor(accent());c.drawPath(p,paint);
        }
    }

    private void addCodePractice(AcademicBook.Unit unit){
        String current=unit.asset(cpp);
        boolean language=cpp;
        if(current==null){ current=unit.asset(!cpp); language=!cpp; }
        if(current==null)return; // Conceptual/reference units never simulate a compiler result.
        final boolean sampleCpp=language;
        final String asset=current;
        LinearLayout code=card();
        eyebrow(code,"Executable worked example \u00B7 "+(sampleCpp?"C++":"C"));
        LinearLayout switcher=new LinearLayout(getContext());
        for(boolean choice:new boolean[]{false,true}){
            if(unit.asset(choice)==null)continue;
            Button option=choice==sampleCpp?Design.primary(getContext(),light,choice?"C++":"C")
                    :Design.ghost(getContext(),light,choice?"C++":"C");
            option.setMinWidth(0);
            option.setOnClickListener(v->{cpp=choice;showUnit(unit);});
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
            lp.setMargins(dp(3),dp(4),dp(3),dp(8));
            switcher.addView(option,lp);
        }
        code.addView(switcher,new LinearLayout.LayoutParams(-1,-2));
        String source;
        try{source=AssetText.read(getContext(),asset);}
        catch(Exception problem){
            prose(code,"This offline sample could not be loaded. Read the worked trace above instead.",14,true);
            canvas.addView(code);
            return;
        }
        TextView sourceView=Design.text(getContext(),"",13,Design.ink(light),false);
        SpannableString styled=new SpannableString(source.trim());
        SyntaxHighlighter.apply(styled,light);
        sourceView.setText(styled);
        sourceView.setTypeface(Typeface.MONOSPACE);
        sourceView.setTextIsSelectable(true);
        sourceView.setPadding(dp(10),dp(12),dp(10),dp(12));
        sourceView.setBackground(Design.outlined(getContext(),Design.code(light),10,Design.line(light)));
        HorizontalScrollView horizontal=new HorizontalScrollView(getContext());
        horizontal.addView(sourceView,new HorizontalScrollView.LayoutParams(-2,-2));
        code.addView(horizontal,new LinearLayout.LayoutParams(-1,-2));
        String input=unit.sampleInput;
        if(input!=null&&!input.isEmpty())prose(code,"Sample standard input: "+input.trim(),14,true);
        prose(code,"You may predict the console output, or run now without a prediction. Your answer is compared only with actual successful compiler output.",14,false);
        EditText prediction=new EditText(getContext());
        prediction.setTextColor(Design.ink(light));
        prediction.setHintTextColor(Design.muted(light));
        prediction.setHint("Optional: your predicted output");
        prediction.setTypeface(Typeface.MONOSPACE);
        prediction.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        prediction.setMinLines(2);
        prediction.setMaxLines(5);
        prediction.setFilters(new InputFilter[]{new InputFilter.LengthFilter(2000)});
        prediction.setPadding(dp(10),dp(10),dp(10),dp(10));
        prediction.setBackground(Design.outlined(getContext(),Design.surfaceHigh(light),12,Design.line(light)));
        code.addView(prediction,new LinearLayout.LayoutParams(-1,-2));
        Button run=Design.primary(getContext(),light,"Let's run and see");
        run.setOnClickListener(v->compiler.run(asset,sampleCpp,prediction.getText().toString(),unit.sampleInput));
        addSpaced(code,run,10);
        canvas.addView(code);
    }

    private void addKnowledgeCheck(AcademicBook.Unit unit){
        LinearLayout check=card();
        eyebrow(check,"Knowledge check \u00B7 optional");
        prose(check,unit.quiz,16,false);
        TextView reason=Design.text(getContext(),"",14,Design.ink(light),false);
        reason.setVisibility(GONE);
        reason.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        android.content.SharedPreferences prefs=getContext().getSharedPreferences("academy",Context.MODE_PRIVATE);
        for(int choice:MixedPractice.order(prefs,"book:"+unit.id,unit.options.length)){
            Button option=Design.ghost(getContext(),light,unit.options[choice]);
            option.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            option.setMinWidth(0);
            option.setOnClickListener(v->{
                boolean correct=choice==unit.correct;
                reason.setText((correct?"Correct. ":"Review: ") + unit.quizFeedback);
                reason.setTextColor(correct?Design.accent(getContext(),light):Design.ink(light));
                reason.setVisibility(VISIBLE);
                if(correct&&celebratedUnits.add(unit.id)){
                    LearningFeedback.celebrate(getContext(),reason,prefs.getBoolean("success_sound",true),
                            prefs.getBoolean("success_motion",true),prefs.getBoolean(LearningFeedback.PREF_HAPTICS,true));
                }
            });
            addSpaced(check,option,6);
        }
        addSpaced(check,reason,10);
        canvas.addView(check);
    }

    private void addExam(AcademicBook.Unit unit){
        LinearLayout exam=card();
        eyebrow(exam,"Academic exam practice \u00B7 original question");
        prose(exam,unit.exam,16,false);
        prose(exam,"Try this on paper, then compare with the marking guide. This is an original study task based on the cited section; it is not an official exam paper.",13,true);
        TextView model=Design.text(getContext(),unit.model,15,Design.ink(light),false);
        model.setPadding(dp(10),dp(10),dp(10),dp(10));
        model.setBackground(Design.outlined(getContext(),Design.surfaceHigh(light),10,Design.line(light)));
        model.setTextIsSelectable(true);
        model.setVisibility(GONE);
        Button reveal=Design.ghost(getContext(),light,"Show marking guide");
        reveal.setOnClickListener(v->{
            boolean show=model.getVisibility()!=VISIBLE;
            model.setVisibility(show?VISIBLE:GONE);
            reveal.setText(show?"Hide marking guide":"Show marking guide");
        });
        addSpaced(exam,reveal,8);
        addSpaced(exam,model,8);
        canvas.addView(exam);
    }
    private void addReference(AcademicBook.Unit unit){
        LinearLayout ref=card();
        eyebrow(ref,"Academic reference");
        prose(ref,AcademicBook.TITLE+" \u00B7 "+AcademicBook.AUTHOR+" \u00B7 "+AcademicBook.EDITION,14,false);
        prose(ref,unit.reference(),14,true);
        canvas.addView(ref);
    }
    private void tableRow(LinearLayout owner,String[] cells,boolean header,int index){
        LinearLayout row=new LinearLayout(getContext());
        row.setBaselineAligned(false);
        row.setBackgroundColor(header?Design.accentSoft(light):index%2==0?Design.surfaceHigh(light):Design.surface(light));
        for(int i=0;i<cells.length;i++){
            TextView cell=Design.text(getContext(),cells[i],header?12:13,
                    header?Design.ink(light):i==0?Design.accent(getContext(),light):Design.ink(light),header||i==0);
            cell.setMinWidth(0);
            cell.setPadding(dp(6),dp(8),dp(6),dp(8));
            float weight=cells.length==2?(i==0?1f:1.5f):i==0?.92f:1.2f;
            row.addView(cell,new LinearLayout.LayoutParams(0,-2,weight));
        }
        owner.addView(row,new LinearLayout.LayoutParams(-1,-2));
    }
    private LinearLayout card(){
        LinearLayout card=new LinearLayout(getContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14),dp(14),dp(14),dp(14));
        card.setBackground(Design.outlined(getContext(),Design.surface(light),14,Design.line(light)));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.topMargin=dp(6);p.bottomMargin=dp(12);
        card.setLayoutParams(p);
        return card;
    }
    private void eyebrow(LinearLayout owner,String value){
        TextView view=Design.eyebrow(getContext(),value,Design.accent(getContext(),light));
        view.setPadding(0,dp(5),0,dp(7));
        owner.addView(view,new LinearLayout.LayoutParams(-1,-2));
    }
    private void title(LinearLayout owner,String value,int size){
        TextView view=Design.text(getContext(),value,size,Design.ink(light),true);
        view.setPadding(0,0,0,dp(9));
        owner.addView(view,new LinearLayout.LayoutParams(-1,-2));
    }
    private void prose(LinearLayout owner,String value,int size,boolean muted){
        TextView view=Design.text(getContext(),value,size,muted?Design.muted(light):Design.ink(light),false);
        view.setPadding(0,0,0,dp(10));
        view.setTextIsSelectable(true);
        owner.addView(view,new LinearLayout.LayoutParams(-1,-2));
    }
    private void addSpaced(LinearLayout owner,View view,int top){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.topMargin=dp(top);
        owner.addView(view,p);
    }
    private void configureClicks(){
        LearningFeedback.configureClicks(this,getContext().getSharedPreferences("academy",Context.MODE_PRIVATE)
                .getBoolean("click_sounds",true));
    }
    private int dp(int n){return Design.dp(getContext(),n);}
}
