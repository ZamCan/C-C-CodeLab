package com.zamcan.codelab;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Offline academy and source workspace. No fabricated compiler or certificate results. */
public final class MainActivity extends Activity {
    /** CodeLab currently provides an English-only interface, independent of device language. */
    @Override protected void attachBaseContext(Context base) {
        android.content.res.Configuration config = new android.content.res.Configuration(base.getResources().getConfiguration());
        config.setLocale(Locale.ENGLISH);
        config.setLocales(new android.os.LocaleList(Locale.ENGLISH));
        super.attachBaseContext(base.createConfigurationContext(config));
    }

    private int INK=0xfff5f0fa, MUTED=0xffc0b6cf, MINT=0xffc7afff, LILAC=0xffd8c6ff;
    private boolean light;
    private LinearLayout content;
    private ProjectStore store;
    private WorkspaceRepository workspaces;
    private String project="Practice";
    private LearningStore progress;
    private CodeLabAccount account;
    private LearningSync learningSync;
    /** Last server-verified Appwrite user ID. It selects a local database, nothing more. */
    private String verifiedAccountId;
    /** True only while Appwrite has confirmed the session in this process. */
    private boolean onlineVerified;
    private static final String LAST_VERIFIED_USER = "last_verified_account";
    private long accountVerificationGeneration;
    private android.content.SharedPreferences preferences;
    private boolean cpp, dirty, highlighting;
    private int activeLesson, activeStage;
    private Runnable readingBack, quizBack;
    private String screen="home", filename="main.c", exportSource="";
    private CodeEditor editor;
    private TextView saveStatus;
    private OfflineCompiler compiler;
    private CodeLabAds ads;
    private boolean scratch;
    private String scratchFile="main.c", scratchSource="";
    private LinearLayout editorPane, outputPane;
    private FrameLayout workspace;
    private boolean outputVisible;
    private EditText stdinInput;
    private CheckBox buildAll;
    private TextView outputState, editorState, diagnosticsView, stdoutView, stderrView;
    private Button runButton, runAgainButton;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable autosave=() -> saveSource(false);

    @Override public void onCreate(Bundle state) {
        light=AppAppearance.isLight(this);
        if(light) {setTheme(R.style.AppThemeLight);INK=0xff172440;MUTED=0xff52617a;MINT=0xff664591;LILAC=0xff7250b5;}
        MINT=AppAppearance.color(AppAppearance.choice(getSharedPreferences("academy",MODE_PRIVATE)),light);
        super.onCreate(state);
        getWindow().setStatusBarColor(light?0xfffffbff:0xff100b19);
        getWindow().setNavigationBarColor(light?0xfff7f1fc:0xff1a1225);
        getWindow().getDecorView().setSystemUiVisibility(light?
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0);
        preferences=getSharedPreferences("academy", MODE_PRIVATE);
        ads=new CodeLabAds(this,settings());
        account=CodeLabAccount.shared(this);
        learningSync=new LearningSync(this);
        openRememberedLearner();
        cpp=preferences.getBoolean("cpp", false);
        filename=preferences.getString("file", "main.c");
        if(!openWorkspaces())return;
        if(state!=null && "editor".equals(state.getString("screen"))) {
            if(state.getBoolean("scratch",false)) studio();
            else openEditor(state.getString("file",filename));
        }
        else if(state!=null && "lesson".equals(state.getString("screen"))) lesson(state.getInt("lesson"));
        else if(state!=null && ("academy".equals(state.getString("screen")) || "practice".equals(state.getString("screen"))))
            courseLibrary("practice".equals(state.getString("screen")));
        else if(state!=null && "appearance".equals(state.getString("screen"))) appearance();
        else if(state!=null && "settings".equals(state.getString("screen"))) settingsScreen();
        else home();
    }
    /**
     * Opens the learner storage used in the previous session. A remembered ID only chooses a
     * private local database; it never authorizes upload or download. Cloud work waits for
     * Appwrite to confirm the session.
     */
    private void openRememberedLearner() {
        String remembered=settings().getString(LAST_VERIFIED_USER,null);
        if(remembered!=null && remembered.matches("[A-Za-z0-9_-]{1,36}")){
            verifiedAccountId=remembered;
            onlineVerified=false;
            preferences=getSharedPreferences("academy_user_"+remembered,MODE_PRIVATE);
            progress=new LearningStore(this,remembered);
            return;
        }
        verifiedAccountId=null;
        onlineVerified=false;
        progress=new LearningStore(this);
        progress.importLegacy(preferences);
    }
    /** Verifies the server session; account storage is opened only for a confirmed identity. */
    private void restoreVerifiedAccount() {
        if(account==null)return;
        final long request=++accountVerificationGeneration;
        account.verify(new CodeLabAccount.Result() {
            @Override public void authenticated(String id) {
                runOnUiThread(()->{
                    if(isFinishing() || isDestroyed() || request!=accountVerificationGeneration)return;
                    if(id.equals(verifiedAccountId)){
                        boolean newlyVerified=!onlineVerified;
                        onlineVerified=true;
                        if(learningSync!=null)learningSync.sync(progress);
                        if(newlyVerified && "profile".equals(screen))progressSettings();
                        else if(newlyVerified && "home".equals(screen))home();
                        return;
                    }
                    switchToAccount(id);
                });
            }
            @Override public void unavailable(String reason) {
                // Offline: the last verified learner keeps working locally. No cloud call is
                // made until Appwrite verifies the session again, and nothing is deleted.
                runOnUiThread(()->{
                    if(request!=accountVerificationGeneration)return;
                    boolean wasVerified=onlineVerified;
                    onlineVerified=false;
                    if(wasVerified && "profile".equals(screen))progressSettings();
                    else if(wasVerified && verifiedAccountId!=null && "home".equals(screen))home();
                });
            }
            @Override public void unauthenticated(String reason) {
                runOnUiThread(()->{
                    if(isFinishing() || isDestroyed() || request!=accountVerificationGeneration)return;
                    if(verifiedAccountId==null)return;
                    // Expired or revoked session: close the account database and return to
                    // guest storage. Account data stays on disk for a later sign-in.
                    saveSource(false);
                    closeLearnerStorage();
                    settings().edit().remove(LAST_VERIFIED_USER).apply();
                    preferences=settings();
                    verifiedAccountId=null;
                    onlineVerified=false;
                    progress=new LearningStore(MainActivity.this);
                    progress.importLegacy(preferences);
                    if(!reopenLearnerWorkspace())return;
                    home();
                });
            }
        });
    }
    /** Closes the active learner database without deleting any stored progress. */
    private void closeLearnerStorage() {
        if(learningSync!=null)learningSync.cancel();
        if(progress!=null){progress.close();progress=null;}
    }
    /** Activates a newly verified account; invalidates every callback from the previous one. */
    private void switchToAccount(String id) {
        saveSource(false);
        if(learningSync!=null)learningSync.cancel();
        if(progress!=null)progress.close();
        verifiedAccountId=id;
        onlineVerified=true;
        settings().edit().putString(LAST_VERIFIED_USER,id).apply();
        preferences=getSharedPreferences("academy_user_"+id,MODE_PRIVATE);
        progress=new LearningStore(MainActivity.this,id);
        if(learningSync!=null)learningSync.sync(progress);
        if(!reopenLearnerWorkspace())return;
        home();
    }
    /**
     * Ends the Appwrite session. The learner database is closed only after the server confirms
     * the sign-out, so a failed sign-out never strands account data behind a guest store.
     */
    private void signOut(Runnable after) {
        if(learningSync!=null)learningSync.cancel();
        final long request=++accountVerificationGeneration;
        account.service().deleteSession("current",new io.appwrite.coroutines.CoroutineCallback<>((result,error)->runOnUiThread(()->{
            if(isFinishing() || isDestroyed() || request!=accountVerificationGeneration)return;
            if(error!=null){
                restoreVerifiedAccount();
                message("Could not sign out","The session could not be closed. Check your connection and try again.");
                return;
            }
            if(progress!=null)progress.close();
            settings().edit().remove(LAST_VERIFIED_USER).apply();
            verifiedAccountId=null;
            onlineVerified=false;
            preferences=settings();
            progress=new LearningStore(MainActivity.this);
            progress.importLegacy(preferences);
            if(!reopenLearnerWorkspace())return;
            if(after!=null)after.run();else home();
        })));
    }
    /** Merges guest progress only after an explicit confirmation from the learner. */
    private void offerGuestTransfer() {
        new AlertDialog.Builder(this).setTitle("Copy guest progress?")
            .setMessage("Completed guest checkpoints will be merged into this account and queued for upload. Guest progress is not uploaded and is not deleted.")
            .setPositiveButton("Copy",(d,w)->transferGuestProgress())
            .setNegativeButton("Cancel",null).show();
    }
    private void transferGuestProgress() {
        final String owner=verifiedAccountId;
        final LearningStore target=progress;
        if(owner==null || target==null || target.isGuest())return;
        new Thread(()->{
            String status;
            try(LearningStore guest=new LearningStore(getApplicationContext())){
                target.mergeProgress(guest.exportProgress());
                target.enqueueAllForUpload(owner);
                status="Guest progress copied to this account";
            }catch(Exception e){status="Guest progress could not be copied";}
            final String report=status;
            runOnUiThread(()->{
                if(isFinishing() || isDestroyed())return;
                Toast.makeText(this,report,Toast.LENGTH_LONG).show();
                if(learningSync!=null)learningSync.sync(target);
            });
        },"guest-progress-copy").start();
    }
    /** Device-wide settings; learner content stays in account-scoped preferences. */
    private android.content.SharedPreferences settings() {
        return getSharedPreferences("academy",MODE_PRIVATE);
    }
    /**
     * Source workspaces are account-scoped, so one learner's saved code is not listed for a
     * different identity on the same device. Guest keeps the legacy shared workspace.
     */
    private File learnerFilesDir() {
        if(verifiedAccountId==null)return getFilesDir();
        String scope=LearnerDatabaseNames.forVerifiedUser(verifiedAccountId).replace(".db","");
        return new File(getFilesDir(),"learners/"+scope);
    }
    private boolean openWorkspaces() {
        try {
            workspaces=new WorkspaceRepository(learnerFilesDir());
            project=preferences.getString("project","Practice");
            store=workspaces.open(project);
            if(!store.exists("main.c"))store.write("main.c",Curriculum.C[0].code);
            if(!store.exists("main.cpp"))store.write("main.cpp",Curriculum.CPP[0].code);
            return true;
        } catch(IOException e){fatal(e);return false;}
    }
    /** Reopens the active learner's workspace after an identity change. */
    private boolean reopenLearnerWorkspace() {
        handler.removeCallbacks(autosave);
        editor=null;dirty=false;
        return openWorkspaces();
    }
    @Override protected void onResume() {
        super.onResume();
        if(account!=null)restoreVerifiedAccount();
    }
    // Android 16 no longer calls Activity.onBackPressed for target 36.
    // Let the system handle Back on the home screen, including predictive animations.
    private Runnable removeBackCallback;

    private void updateBackNavigation() {
        if (Build.VERSION.SDK_INT < 33) return;
        if ("home".equals(screen)) {
            if (removeBackCallback != null) removeBackCallback.run();
            removeBackCallback = null;
        } else if (removeBackCallback == null) {
            android.window.OnBackInvokedDispatcher dispatcher = getOnBackInvokedDispatcher();
            android.window.OnBackInvokedCallback callback = this::navigateBack;
            dispatcher.registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback);
            removeBackCallback = () -> dispatcher.unregisterOnBackInvokedCallback(callback);
        }
    }

    @Override public void setContentView(View view) {
        if(compiler!=null){compiler.close();compiler=null;}
        if(ads!=null)ads.detach();
        super.setContentView(view);
        updateBackNavigation();
        LearningFeedback.configureClicks(view,preferences==null||preferences.getBoolean("click_sounds",true));
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        saveSource(false); out.putString("screen",screen); out.putInt("lesson",activeLesson); out.putInt("stage",activeStage);
        out.putBoolean("scratch",scratch); out.putString("file",filename);
        super.onSaveInstanceState(out);
    }
    @Override protected void onPause() { saveSource(false); super.onPause(); }
    @Override protected void onDestroy() {
        if (removeBackCallback != null) removeBackCallback.run();
        if (compiler != null) compiler.close();
        if (learningSync != null) learningSync.cancel();
        handler.removeCallbacksAndMessages(null);
        if (ads != null) ads.destroy();
        if (progress != null) progress.close();
        super.onDestroy();
    }
    @Override public void onBackPressed() {
        if ("home".equals(screen)) super.onBackPressed();
        else navigateBack();
    }
    private void navigateBack() {
        if("editor".equals(screen)&&outputVisible){showOutput(false);return;}
        if("story".equals(screen) && readingBack!=null)readingBack.run();
        else if("quiz".equals(screen) && quizBack!=null)quizBack.run();
        else if("lesson".equals(screen)||"lesson_result".equals(screen)) courseMap();
        else if("course".equals(screen)||"practice".equals(screen))academy();
        else if(java.util.Arrays.asList("appearance","status","inbox","sample_certificate","references","profile").contains(screen))settingsScreen();
        else if("labs".equals(screen)||"history".equals(screen)||"achievements".equals(screen)||"projects".equals(screen))courseLibrary(true);
        else if("guide".equals(screen))projects();
        else if(leaveEditor()) home();
    }
    private int dp(float n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    private void fatal(Exception e) { new AlertDialog.Builder(this).setTitle("Storage unavailable").setMessage(e.getMessage()).setPositiveButton("Close",(d,w)->finish()).setCancelable(false).show(); }
    private void error(Exception e) { new AlertDialog.Builder(this).setTitle("Could not complete action").setMessage(e.getMessage()).setPositiveButton("OK",null).show(); }
    private void message(String title,String body) { new AlertDialog.Builder(this).setTitle(title).setMessage(body).setPositiveButton("Got it",null).show(); }
    private boolean leaveEditor() { if(editor==null)return true; if(scratch){saveSource(false);return true;} return !dirty || saveSource(true); }
    /** Native elevated surface: quiet fill, hairline border and a generous corner radius. */
    private GradientDrawable glass(boolean accent) {
        GradientDrawable d=new GradientDrawable();
        d.setCornerRadius(dp(14));
        d.setColor(light?(accent?0xfff6f9ff:0xffffffff):(accent?0xff281e39:0xff1b1427));
        d.setStroke(dp(1),light?(accent?0x332f5fe8:0x1a1d3a6b):(accent?0x547a6595:0x4168547c));
        return d;
    }
    private TextView label(String text,int size,int color) {
        TextView v=new TextView(this); v.setText(text); v.setTextSize(size); v.setTextColor(color);
        v.setLineSpacing(dp(3),1); v.setPadding(0,dp(5),0,dp(5)); return v;
    }
    private void title(LinearLayout parent,String text,int size) { TextView t=label(text,size,INK); t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL)); parent.addView(t); }
    private void body(LinearLayout parent,String text) { parent.addView(label(text,16,MUTED)); }
    private LinearLayout panel(boolean accent) {
        LinearLayout p=new LinearLayout(this); p.setOrientation(LinearLayout.VERTICAL);
        p.setPadding(dp(20),dp(18),dp(20),dp(18)); p.setBackground(glass(accent));
        p.setElevation(dp(2));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=dp(14); p.setLayoutParams(lp); content.addView(p); return p;
    }
    private void action(LinearLayout parent,String text,boolean primary,Runnable run) {
        Button b=new Button(this); b.setText(text); b.setAllCaps(false); b.setTextSize(16);
        b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL)); b.setLetterSpacing(0.01f);
        b.setTextColor(primary?(light && settings().contains("appearance_accent")?Color.WHITE:0xff221327):INK); b.setMinHeight(dp(52));
        b.setPadding(dp(16),dp(12),dp(16),dp(12));
        GradientDrawable background;
        if(primary){
            background=new GradientDrawable();
            background.setColor(settings().contains("appearance_accent")?MINT:0xffffbd39);
            background.setCornerRadius(dp(16));
        } else {
            background=new GradientDrawable();
            background.setCornerRadius(dp(16));
            background.setColor(light?0xffffffff:0xff291f39);
            background.setStroke(dp(1),light?0x33223a6b:0x4d9ab4e8);
        }
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(primary?0x40ffffff:0x33758cdb),background,null));
        b.setElevation(dp(primary?2:0));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.topMargin=dp(10); b.setLayoutParams(lp);
        b.setOnClickListener(v->run.run()); parent.addView(b);
    }
    private void shell(String name,String eyebrow,String heading,String subtitle) {
        handler.removeCallbacks(autosave); editor=null; dirty=false; screen=name;
        FrameLayout root=new FrameLayout(this); root.setBackgroundColor(light?0xfffffbff:0xff100b19);
        LinearLayout stack=new LinearLayout(this); stack.setOrientation(LinearLayout.VERTICAL); root.addView(stack,new FrameLayout.LayoutParams(-1,-1));
        root.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());return insets;});
        stack.addView(topBar(name),new LinearLayout.LayoutParams(-1,dp(58)));
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); stack.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        content=new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); int gutter=Math.max(dp(18),(getResources().getDisplayMetrics().widthPixels-dp(640))/2);
        content.setPadding(gutter,dp(6),gutter,dp(20)); scroll.addView(content);
        if(!eyebrow.isEmpty())content.addView(label(eyebrow,12,MINT)); if(!heading.isEmpty())title(content,heading,28); if(!subtitle.isEmpty())body(content,subtitle);
        if(!eyebrow.isEmpty()||!heading.isEmpty()||!subtitle.isEmpty()){View gap=new View(this);content.addView(gap,new LinearLayout.LayoutParams(1,dp(14)));}
        stack.addView(bottomNav(name),new LinearLayout.LayoutParams(-1,-2));
        setContentView(root);
        if(ads!=null)ads.attach(stack,name);
    }
    /** Compact app bar: brand or back on the left, settings overflow on the right. */
    private View topBar(String name) {
        LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setPadding(dp(10),0,dp(8),0);
        if(!"home".equals(name)){
            Button back=compactButton("‹",this::onBackPressed);back.setTextSize(28);back.setContentDescription("Back");
            bar.addView(back,new LinearLayout.LayoutParams(dp(48),dp(48)));
        } else {
            ImageView mark=new ImageView(this);
            mark.setImageResource(R.drawable.ic_codelab_brand);
            mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            bar.addView(mark,new LinearLayout.LayoutParams(dp(44),dp(44)));
        }
        String barTitle=headingFor(name);
        TextView heading=label(barTitle,17,INK);heading.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        heading.setPadding(dp(10),0,0,0);bar.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        if("academy".equals(name)||"practice".equals(name)){
            ImageButton search=new ImageButton(this);
            search.setImageResource(android.R.drawable.ic_menu_search);
            search.setColorFilter(INK);
            search.setBackground(Design.pressable(this,Design.fill(this,Color.TRANSPARENT,24),0x338a6ca8));
            search.setContentDescription("Search courses and labs");
            search.setOnClickListener(v->searchCatalog());
            bar.addView(search,new LinearLayout.LayoutParams(dp(48),dp(48)));
        }
        ImageButton more=new ImageButton(this);more.setImageResource(R.drawable.ic_more_vert);
        more.setColorFilter(MINT);more.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22758cdb),null,null));
        more.setContentDescription("Settings and more");more.setPadding(dp(12),dp(12),dp(12),dp(12));
        more.setOnClickListener(this::showOverflow);bar.addView(more,new LinearLayout.LayoutParams(dp(48),dp(48)));
        return bar;
    }
    private String headingFor(String name){
        if("home".equals(name))return "CodeLab C & C++";
        if("editor".equals(name))return "Compiler";
        if("academy".equals(name)||"practice".equals(name))return "Courses";
        if("story".equals(name))return "Reading";
        if("quiz".equals(name))return "Checkpoint";
        if("labs".equals(name))return "Labs";
        if("history".equals(name))return "History";
        if("course".equals(name))return "Course outline";
        if("pathways".equals(name))return "Courses";
        if("projects".equals(name))return "Projects";
        if("guide".equals(name))return "Project lab";
        if("achievements".equals(name))return "Achievements";
        if("references".equals(name))return "References";
        if("settings".equals(name))return "Settings";
        if("profile".equals(name))return "Learning profile";
        if("lesson_result".equals(name))return "Lesson results";
        if("appearance".equals(name))return "Appearance";
        if("status".equals(name))return "About";
        if("inbox".equals(name))return "Notifications";
        return "CodeLab";
    }
    private void showOverflow(View anchor) {
        if(editor!=null && !leaveEditor())return;
        settingsScreen();
    }

    private void settingsScreen() {
        shell("settings","","","");
        section("ACCOUNT");
        setting("Learning profile",this::progressSettings);
        section("PREFERENCES");
        setting("Appearance",this::appearance);
        setting("Sound & motion",this::feedbackSettings);
        setting("Study reminders",this::reminderSettings);
        setting("Notifications",this::notificationInbox);
        section("ABOUT");
        setting("About CodeLab",this::status);
        setting("Academic references",this::academicReferences);
        setting("Certificate preview",this::sampleCertificate);
        if((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0) setting("Test advertising",this::advertisingSettings);
    }

    private void setting(String text,Runnable open) {
        Button link=new Button(this,null,android.R.attr.borderlessButtonStyle);
        link.setAllCaps(false);
        link.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        link.setPadding(dp(12),0,dp(12),0);
        link.setText(text);
        link.setTextSize(16);
        link.setTextColor(INK);
        link.setMinHeight(dp(48));
        link.setOnClickListener(v->open.run());
        content.addView(link,new LinearLayout.LayoutParams(-1,-2));
    }

    /** Persistent bottom navigation shared by every reading and workspace surface. */
    private View bottomNav(String name) {
        LinearLayout nav=new LinearLayout(this);
        nav.setPadding(dp(8),dp(4),dp(8),dp(4));
        nav.setBackgroundColor(light?0xfff7f1fc:0xff1a1225);
        String[] tabs={"Home","Compiler","Courses"};
        int[] icons={R.drawable.ic_nav_home,R.drawable.ic_nav_code,R.drawable.ic_nav_courses};
        int selected="home".equals(name)?0:("studio".equals(name)||"editor".equals(name)?1:
            java.util.Arrays.asList("academy","practice","lesson_result","story","quiz","labs","history","course","pathways","projects","guide","achievements","lesson").contains(name)?2:-1);
        for(int i=0;i<tabs.length;i++){
            final int destination=i;
            TextView tab=label(tabs[i],12,i==selected?INK:MUTED);
            tab.setGravity(Gravity.CENTER);
            tab.setFocusable(true);
            tab.setSelected(i==selected);
            tab.setPadding(dp(4),dp(5),dp(4),dp(5));
            tab.setCompoundDrawablePadding(dp(2));
            Drawable icon=getDrawable(icons[i]).mutate();
            icon.setTint(i==selected?MINT:MUTED);
            tab.setCompoundDrawablesWithIntrinsicBounds(null,icon,null,null);
            GradientDrawable surface=new GradientDrawable();
            surface.setCornerRadius(dp(16));
            surface.setColor(i==selected?(light?0xffe9def8:0xff38294e):Color.TRANSPARENT);
            tab.setBackground(new RippleDrawable(ColorStateList.valueOf(0x338a6ca8),surface,null));
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,-2,1);
            params.setMargins(dp(3),0,dp(3),0);
            tab.setMinHeight(dp(48));
            nav.addView(tab,params);
            tab.setOnClickListener(v->{
                if(destination==1 && "editor".equals(screen)){
                    if(outputVisible)showOutput(false);
                    return;
                }
                if(leaveEditor()){if(destination==0)home();else if(destination==1)studio();else academy();}});
        }
        return nav;
    }
    private void artwork(LinearLayout parent) {
        ImageView art=new ImageView(this);BitmapFactory.Options options=new BitmapFactory.Options();options.inSampleSize=2;
        art.setImageBitmap(BitmapFactory.decodeResource(getResources(),light?R.drawable.academy_art_light:R.drawable.academy_art_dark,options));
        art.setScaleType(ImageView.ScaleType.FIT_CENTER);art.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams layout=new LinearLayout.LayoutParams(-1,dp(144));layout.bottomMargin=dp(12);parent.addView(art,layout);
    }
    private void section(String text) {
        TextView heading=label(text,12,MUTED);
        heading.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        heading.setLetterSpacing(0.09f);
        heading.setPadding(dp(4),dp(20),0,dp(10));
        content.addView(heading);
    }
    private void row(LinearLayout parent,String number,String name,String detail,boolean enabled,Runnable open) {
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14),dp(14),dp(14),dp(14));row.setMinimumHeight(dp(68));
        TextView marker=label(number,15,enabled?MINT:MUTED);marker.setGravity(Gravity.CENTER);marker.setTypeface(Typeface.MONOSPACE);
        row.addView(marker,new LinearLayout.LayoutParams(dp(40),-2));
        LinearLayout text=new LinearLayout(this);text.setOrientation(LinearLayout.VERTICAL);text.setPadding(dp(10),0,dp(10),0);
        TextView title=label(name,17,INK);title.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));text.addView(title);
        text.addView(label(detail,14,enabled?MUTED:light?0xff8a97ad:0xff8fa1bd));
        row.addView(text,new LinearLayout.LayoutParams(0,-2,1));
        TextView arrow=label("›",22,enabled?MINT:light?0xffb4bfd0:0xff63769a);row.addView(arrow,new LinearLayout.LayoutParams(dp(18),-2));
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(light?0x1a2f5fe8:0x33a8c6ff),null,null));
        row.setFocusable(true);row.setContentDescription(name+". "+detail);row.setOnClickListener(v->open.run());parent.addView(row);
        View line=new View(this);line.setBackgroundColor(light?0x141d3a6b:0x1a9ab4e8);parent.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));
    }
    /** Offline-first inbox. Cloud push delivery requires an authenticated target and provider. */
    private void notificationInbox() {
        shell("inbox","LEARNING","Notifications","Learning activity saved on this device.");
        LinearLayout controls=panel(false);
        action(controls,"Notification preferences",false,this::reminderSettings);
        action(controls,"Mark all as read",false,()->{NotificationInbox.markRead(this);notificationInbox();});
        org.json.JSONArray entries=NotificationInbox.items(this);
        if(entries.length()==0){
            LinearLayout empty=panel(false);
            body(empty,"No notifications yet. Your study reminders and future course announcements will appear here.");
        }
        for(int i=0;i<entries.length();i++){
            org.json.JSONObject event=entries.optJSONObject(i);
            if(event==null)continue;
            LinearLayout item=panel(false);
            String heading=event.optString("title","Learning update");
            title(item,(event.optBoolean("read",false)?"":"●  ")+heading,18);
            body(item,event.optString("body",""));
            long time=event.optLong("time",0);
            if(time>0)body(item,android.text.format.DateFormat.getMediumDateFormat(this).format(new java.util.Date(time)));
        }
    }

    private void home() {
        shell("home","","","");
        boolean introduced=preferences.getBoolean("intro_checkpoint_v1",false);
        String track=cpp?"C++":"C";
        TextView heading=label("Your workspace",28,INK);
        heading.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        heading.setLetterSpacing(-.035f);
        heading.setPadding(0,dp(6),0,dp(18));
        content.addView(heading);
        destination("Compiler","Write and run code",true,this::studio);
        destination("Learn C/C++","Lessons and projects",false,this::academy);
        if(introduced){
            LessonScript.Lesson[] lessons=LessonScript.lessons(cpp);
            int index=Math.max(0,Math.min(lessons.length-1,preferences.getInt(courseKey()+":resume",0)));
            section("CONTINUE LEARNING");
            row(content,String.valueOf(index+1),lessons[index].title,track+" foundations · Resume your saved lesson",true,()->lesson(index));
            courseMeter(content,completed(),lessons.length);
        }else{
            section("FIRST LESSON");
            row(content,"01","How does a program work?","Start the introduction",true,this::programmingIntroduction);
        }
    }

    private void sampleCertificate() {
        shell("sample_certificate","","Certificate preview","");
        LinearLayout preview=panel(false);
        TextView issuer=label("ZAMCAN ACADEMY",12,MINT);
        issuer.setLetterSpacing(.14f);
        preview.addView(issuer);
        TextView award=label("Certificate of completion",28,INK);
        award.setTypeface(Typeface.SERIF);
        preview.addView(award);
        body(preview,"Awarded to");
        title(preview,"Learner name",24);
        body(preview,"For completing the C/C++ foundations course and passing the certificate examination.");
        body(content,"Sample layout only. Issued awards include the learner’s verified result, date and certificate ID.");
    }
    /** One of the two primary home destinations: a large, quiet, native surface. */
    private void destination(String heading,String subtitle,boolean terminal,Runnable open) {
        LinearLayout tile=new LinearLayout(this);
        tile.setGravity(Gravity.CENTER_VERTICAL);
        tile.setPadding(dp(18),dp(12),dp(12),dp(12));
        tile.setMinimumHeight(dp(114));
        tile.setFocusable(true);
        tile.setContentDescription(heading+". "+subtitle);
        int[] colors=terminal
            ? (light?new int[]{0xffd9f7ef,0xffb6ecdc}:new int[]{0xff133332,0xff194641})
            : (light?new int[]{0xffeee8ff,0xffdfd3ff}:new int[]{0xff2c2246,0xff403061});
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,colors);
        bg.setCornerRadius(dp(22));
        bg.setStroke(dp(1),light?0x14231d41:0x20ffffff);
        tile.setBackground(new RippleDrawable(ColorStateList.valueOf(light?0x22132430:0x30ffffff),bg,null));
        LinearLayout copy=new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        TextView title=label(heading,21,INK);
        title.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        title.setLetterSpacing(-.025f);
        copy.addView(title);
        copy.addView(label(subtitle,14,light?0xff39455a:0xffe1e5f3));
        tile.addView(copy,new LinearLayout.LayoutParams(0,-2,1));
        int size=dp(getResources().getConfiguration().screenWidthDp<360?68:90);
        tile.addView(new StudioArt(this,terminal),new LinearLayout.LayoutParams(size,size));
        tile.setOnClickListener(v->open.run());
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
        params.bottomMargin=dp(12);
        content.addView(tile,params);
    }
    private GradientDrawable iconBadge() {
        GradientDrawable badge=new GradientDrawable();badge.setCornerRadius(dp(12));
        badge.setColor(light?0xffeee5ff:0xff35264d);
        badge.setStroke(dp(1),light?0x332f5fe8:0x4d8fb6ff);
        return badge;
    }
    /** Educational references, not sponsorships or claims of textbook reproduction. */
    private void academicReferences() {
        academicReferences(false);
    }
    private void academicReferences(boolean books) {
        shell("references","",books?"Books and tutorials":"Language references","");
        if(books){
            reference("The C Programming Language","Brian Kernighan and Dennis Ritchie","https://www.pearson.com/");
            reference("Programming: Principles and Practice Using C++","Bjarne Stroustrup","https://www.stroustrup.com/programming.html");
            reference("Learn C++","Online C++ tutorials","https://www.learncpp.com/");
        }else{
            reference("C standard","ISO working group WG14","https://www.open-std.org/jtc1/sc22/wg14/");
            reference("C++ standard","ISO working group WG21","https://isocpp.org/std/the-standard");
            reference("cppreference","Language and library reference","https://en.cppreference.com/w/");
        }
        action(content,books?"Language references":"Books and tutorials",false,()->academicReferences(!books));
    }
    private void reference(String name,String detail,String url) {
        row(content,"↗",name,detail,true,()->{
            try {
                Intent intent=new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(url));
                startActivity(intent);
            } catch (ActivityNotFoundException e) {
                message("No browser available",url);
            }
        });
    }
    private void progressSettings() {
        shell("profile","","","");
        title(content,verifiedAccountId==null?"Guest learner":"Your learning account",24);
        body(content,verifiedAccountId==null?"Progress is saved on this device."
            :onlineVerified?"Your Google session is verified.":"Studying offline with your saved progress.");
        section("COURSE PROGRESS");
        for(boolean language:new boolean[]{false,true}){
            LessonScript.Lesson[] lessons=LessonScript.lessons(language);
            String track=language?"cpp-foundation":"c-foundation";
            int finished=0;
            for(int i=0;i<lessons.length;i++)if(progress.completed(track,Integer.toString(i)))finished++;
            row(content,language?"++":"C",language?"C++ foundations":"C foundations",
                finished+" of "+lessons.length+" lessons complete",true,()->{
                    cpp=language;
                    preferences.edit().putBoolean("cpp",language).apply();
                    courseMap();
                });
        }
        section("ACCOUNT");
        if(verifiedAccountId==null){
            setting("Sign in with Google",()->startActivity(new Intent(this,GoogleSignInActivity.class)));
        }else{
            setting("Copy guest progress here",this::offerGuestTransfer);
            setting("Switch Google account",()->signOut(()->startActivity(new Intent(this,GoogleSignInActivity.class))));
            setting("Sign out",()->signOut(null));
        }
    }
    private void reminderSettings() {
        boolean enabled=settings().getBoolean(StudyReminders.PREF,false);
        new AlertDialog.Builder(this).setTitle("Study reminders")
            .setMessage("Daily local reminders at your chosen time, outside quiet hours (10 PM–7 AM). No guest data is uploaded.")
            .setPositiveButton(enabled?"Turn off":"Turn on",(dialog,which)->{
                if(!enabled && android.os.Build.VERSION.SDK_INT>=33 &&
                    checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED)
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},81);
                StudyReminders.configure(this,!enabled);
            }).setNeutralButton("Change time",(dialog,which)->{
                int hour=settings().getInt("study_reminder_hour",18);
                int minute=settings().getInt("study_reminder_minute",0);
                new TimePickerDialog(this,(picker,h,m)->{
                    if(h<7 || h>=22){message("Quiet hours","Choose a time between 7:00 AM and 9:59 PM.");return;}
                    getSharedPreferences("academy",MODE_PRIVATE).edit()
                        .putInt("study_reminder_hour",h).putInt("study_reminder_minute",m).apply();
                    if(getSharedPreferences("academy",MODE_PRIVATE).getBoolean(StudyReminders.PREF,false))
                        StudyReminders.configure(this,true);
                },hour,minute,true).show();
            }).setNegativeButton("Cancel",null).show();
    }
    private void advertisingSettings() {
        boolean enabled=settings().getBoolean("test_ads_opt_in",false);
        new AlertDialog.Builder(this).setTitle("AdMob test banners")
            .setMessage("Optional Google test ads appear only on Home. No real ad units are configured. Consent may be requested. Turning this off disables ad requests on subsequent screens.")
            .setPositiveButton(enabled?"Disable test ads":"Enable test ads",(dialog,which)->{
                settings().edit().putBoolean("test_ads_opt_in",!enabled).apply();
                home();
            }).setNegativeButton("Cancel",null).show();
    }
    private void feedbackSettings() {
        String[] keys={"click_sounds","success_sound","success_motion"};
        boolean[] enabled={preferences.getBoolean(keys[0],true),preferences.getBoolean(keys[1],true),preferences.getBoolean(keys[2],true)};
        new AlertDialog.Builder(this).setTitle("Sound & motion")
            .setMultiChoiceItems(new String[]{"Button click sounds","Checkpoint success tone","Checkpoint animation"},enabled,(dialog,index,checked)->{
                preferences.edit().putBoolean(keys[index],checked).apply();
                LearningFeedback.configureClicks(findViewById(android.R.id.content),preferences.getBoolean("click_sounds",true));
            }).setPositiveButton("Done",null).show();
    }
    private void appearance() {
        shell("appearance","","","");
        section("COLOUR SCHEME");
        LinearLayout swatches=new LinearLayout(this);
        content.addView(swatches);
        int selected=AppAppearance.choice(settings());
        for(int i=0;i<AppAppearance.COLORS.length;i++){
            final int choice=i;
            GradientDrawable dot=new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(AppAppearance.color(i,light));
            Button swatch=new Button(this);
            swatch.setText(i==selected?"✓":"");
            swatch.setTextColor(light?Color.WHITE:0xff211226);
            swatch.setPadding(0,0,0,0);
            swatch.setBackground(new android.graphics.drawable.InsetDrawable(dot,dp(5)));
            swatch.setSelected(i==selected);
            swatch.setContentDescription(AppAppearance.COLORS[i]);
            swatch.setOnClickListener(v->{
                if(choice!=selected){
                    settings().edit().putInt("appearance_accent",choice).apply();
                    recreate();
                }
            });
            swatches.addView(swatch,new LinearLayout.LayoutParams(dp(48),dp(48)));
        }
        body(content,AppAppearance.COLORS[selected]);
        section("BRIGHTNESS");
        RadioGroup themes=new RadioGroup(this);
        content.addView(themes);
        for(String name:AppAppearance.MODES){
            RadioButton option=new RadioButton(this);
            option.setText(name);
            option.setTextColor(INK);
            option.setMinHeight(dp(48));
            themes.addView(option);
            option.setChecked(name.equals(AppAppearance.mode(settings())));
            option.setOnClickListener(v->{
                if(!name.equals(AppAppearance.mode(settings()))){
                    settings().edit().putString("appearance_mode",name).apply();
                    recreate();
                }
            });
        }
    }
    private void status() {
        String version;
        try {
            version=getPackageManager().getPackageInfo(getPackageName(),0).versionName;
        } catch(android.content.pm.PackageManager.NameNotFoundException unavailable){
            version="";
        }
        shell("status","","CodeLab C & C++",version.isEmpty()?"":"Version "+version);
        body(content,"An offline C and C++ academy by ZamCan Academy.");
        row(content,"›","Compiler diagnostics","Test the installed compiler",true,
            ()->startActivity(new Intent(this,CompilerDiagnosticsActivity.class)));
        row(content,"›","Academic references","Books and language standards",true,this::academicReferences);

    }
    private void studio() {
        openScratchWith(preferences.getString("scratch_source",""),preferences.getString("scratch_file","main.c"));
    }
    private String safeSourceName(String file) {
        return file!=null&&file.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,47}\\.(c|cpp|h|hpp)")?file:"main.c";
    }
    private void openScratchWith(String source,String file) {
        scratch=true;filename=safeSourceName(file);scratchFile=filename;
        scratchSource=source==null?"":source;
        preferences.edit().putString("scratch_file",filename).apply();
        openCompilerScreen(scratchSource);
    }
    private void openEditor(String file) {
        if(!leaveEditor()) return;
        String source; try {source=store.read(file);}catch(IOException e){error(e);return;}
        scratch=false;filename=file;
        preferences.edit().putString("file",file).apply();
        openCompilerScreen(source);
    }
    /** A dedicated editor surface. The scratch buffer is complete without a file or save step. */
    private void openCompilerScreen(String source) {
        handler.removeCallbacks(autosave);editor=null;dirty=false;screen="editor";outputVisible=false;
        FrameLayout root=new FrameLayout(this);root.setBackgroundColor(light?0xfffffbff:0xff100b19);
        LinearLayout stack=new LinearLayout(this);stack.setOrientation(LinearLayout.VERTICAL);root.addView(stack,new FrameLayout.LayoutParams(-1,-1));
        root.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());return insets;});
        View toolbar=topBar("editor");
        stack.addView(toolbar,new LinearLayout.LayoutParams(-1,dp(52)));
        workspace=new FrameLayout(this);stack.addView(workspace,new LinearLayout.LayoutParams(-1,0,1));

        editorPane=new LinearLayout(this);editorPane.setOrientation(LinearLayout.VERTICAL);editorPane.setPadding(dp(14),dp(2),dp(14),dp(8));
        workspace.addView(editorPane,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout fileRow=new LinearLayout(this);fileRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView fileName=label(filename,17,INK);fileName.setTypeface(Typeface.create("sans-serif-medium",Typeface.BOLD));fileName.setSingleLine(true);
        fileName.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        fileName.setPadding(0,0,0,0);
        LinearLayout fileInfo=new LinearLayout(this);
        fileInfo.setOrientation(LinearLayout.VERTICAL);
        fileInfo.addView(fileName);
        saveStatus=label(scratch?"Local draft":project+" · Saved",12,MUTED);
        saveStatus.setSingleLine(true);
        saveStatus.setEllipsize(TextUtils.TruncateAt.END);
        saveStatus.setPadding(0,0,0,0);
        fileInfo.addView(saveStatus);
        fileRow.addView(fileInfo,new LinearLayout.LayoutParams(0,-2,1));
        final Button[] languageRef=new Button[1];
        languageRef[0]=compactButton(filename.endsWith(".cpp")||filename.endsWith(".hpp")?"C++17":"C17",()->{
            if(!scratch){message("Language follows the file","Create or open a .c or .cpp file to choose the language. The scratch buffer can switch freely.");return;}
            filename=filename.endsWith(".cpp")?"main.c":"main.cpp";scratchFile=filename;editor.setSourceName(filename);fileName.setText(filename);languageRef[0].setText(filename.endsWith(".cpp")?"C++17":"C17");
            preferences.edit().putString("scratch_file",filename).apply();
        });fileRow.addView(languageRef[0],new LinearLayout.LayoutParams(dp(76),dp(48)));editorPane.addView(fileRow);
        editorState=label("Preparing the compiler…",12,MINT);editorState.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);editorPane.addView(editorState);

        HorizontalScrollView tools=new HorizontalScrollView(this);tools.setHorizontalScrollBarEnabled(false);
        LinearLayout toolRow=new LinearLayout(this);toolRow.setPadding(0,dp(4),0,dp(4));tools.addView(toolRow);
        for(String symbol:new String[]{"{","}","(",")",";","#","[","]","<",">","=","&","*","\"","'","\\",":"}){
            addEditorKey(toolRow,symbol,"Insert "+symbol,()->editor.insertKeyText(symbol));
        }
        addEditorKey(toolRow,"Tab","Indent four spaces",()->editor.insertKeyText("    "));
        addEditorKey(toolRow,"←","Cursor left",()->editor.moveCaret(KeyEvent.KEYCODE_DPAD_LEFT));
        addEditorKey(toolRow,"→","Cursor right",()->editor.moveCaret(KeyEvent.KEYCODE_DPAD_RIGHT));
        addEditorKey(toolRow,"↑","Cursor up",()->editor.moveCaret(KeyEvent.KEYCODE_DPAD_UP));
        addEditorKey(toolRow,"↓","Cursor down",()->editor.moveCaret(KeyEvent.KEYCODE_DPAD_DOWN));
        addEditorKey(toolRow,"End","End of line",()->editor.moveCaret(KeyEvent.KEYCODE_MOVE_END));
        addEditorKey(toolRow,"Undo","Undo edit",()->editor.onTextContextMenuItem(android.R.id.undo));
        addEditorKey(toolRow,"Redo","Redo edit",()->editor.onTextContextMenuItem(android.R.id.redo));
        for(String operation:new String[]{"Cut","Copy","Paste"}){
            addEditorKey(toolRow,operation,operation,()->editSelection(operation));
        }
        addEditorKey(toolRow,scratch?"Save as":"Save","Save source",()->{if(scratch)saveScratchAsFile();else saveSource(true);});
        addEditorKey(toolRow,"Text size","Editor text size",this::textSizeDialog);
        editorPane.addView(tools);

        LinearLayout editorCard=new LinearLayout(this);editorCard.setOrientation(LinearLayout.VERTICAL);editorCard.setPadding(dp(2),dp(2),dp(2),dp(2));
        GradientDrawable editorBackground=new GradientDrawable();editorBackground.setColor(light?0xfff7f9ff:0xff0d172b);editorBackground.setCornerRadius(dp(16));editorBackground.setStroke(dp(1),light?0x225b78a8:0x336f9cdd);editorCard.setBackground(editorBackground);
        editor=new CodeEditor(this,light);editor.setTextColor(INK);editor.setTextSize(preferences.getInt("font",15));editor.setTypeface(Typeface.MONOSPACE);editor.setGravity(Gravity.TOP|Gravity.START);editor.setPadding(dp(56),dp(12),dp(10),dp(12));editor.setBackgroundColor(Color.TRANSPARENT);editor.setMinLines(6);editor.setHorizontallyScrolling(true);editor.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);editor.setFilters(new InputFilter[]{new InputFilter.LengthFilter(ProjectStore.MAX_BYTES)});editor.setContentDescription("Source code editor for "+filename);editor.setHint("Start typing C or C++…");editor.setHintTextColor(light?0xff52617a:0xff94a5bf);editor.setText(source);editor.setLineSpacing(dp(2),1f);
        editor.setSourceName(filename);
        editorPane.addView(editor.assistanceBar());
        editorCard.addView(editor,new LinearLayout.LayoutParams(-1,0,1));editorPane.addView(editorCard,new LinearLayout.LayoutParams(-1,0,1));
        highlight(editor.getText());
        editor.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){}public void afterTextChanged(Editable s){if(highlighting)return;dirty=true;saveStatus.setText(scratch?"Saving draft…":getString(R.string.saving));handler.removeCallbacks(autosave);handler.postDelayed(autosave,700);highlight(s);}});

        stdinInput=new EditText(this);stdinInput.setTextColor(INK);stdinInput.setHintTextColor(MUTED);stdinInput.setHint("Program input (optional)");stdinInput.setContentDescription("Program standard input");stdinInput.setTextSize(15);stdinInput.setMinLines(1);stdinInput.setMaxLines(3);stdinInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(65536)});stdinInput.setBackground(glass(false));stdinInput.setPadding(dp(12),dp(6),dp(12),dp(6));
        LinearLayout.LayoutParams inputParams=new LinearLayout.LayoutParams(-1,dp(48));
        inputParams.topMargin=dp(6);
        editorPane.addView(stdinInput,inputParams);
        if(!scratch){buildAll=new CheckBox(this);buildAll.setText("Build all project files");buildAll.setTextColor(MUTED);buildAll.setTextSize(12);editorPane.addView(buildAll);}else buildAll=null;
        LinearLayout runRow=new LinearLayout(this);runRow.setPadding(0,dp(6),0,0);
        Button files=compactButton("Files",this::filesMenu);runRow.addView(files,new LinearLayout.LayoutParams(0,dp(50),1));
        runButton=new Button(this);runButton.setText("Run");runButton.setAllCaps(false);runButton.setTextSize(16);runButton.setTextColor(Color.WHITE);runButton.setEnabled(false);runButton.setAlpha(.6f);
        GradientDrawable runBackground=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xff106c60,0xff09685b});runBackground.setCornerRadius(dp(15));runButton.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40ffffff),runBackground,null));
        LinearLayout.LayoutParams runParams=new LinearLayout.LayoutParams(0,dp(50),2);runParams.setMarginStart(dp(8));runRow.addView(runButton,runParams);editorPane.addView(runRow);

        outputPane=new LinearLayout(this);outputPane.setOrientation(LinearLayout.VERTICAL);outputPane.setPadding(dp(14),dp(2),dp(14),dp(10));outputPane.setVisibility(View.GONE);
        GradientDrawable outputBackground=new GradientDrawable();outputBackground.setColor(light?0xccf7f9ff:0xcc0d172b);outputBackground.setCornerRadius(dp(16));outputBackground.setStroke(dp(1),light?0x225b78a8:0x336f9cdd);outputPane.setBackground(outputBackground);
        LinearLayout outputHeader=new LinearLayout(this);outputHeader.setGravity(Gravity.CENTER_VERTICAL);
        Button backToEditor=compactButton("‹ Editor",()->showOutput(false));outputHeader.addView(backToEditor,new LinearLayout.LayoutParams(-2,dp(42)));
        TextView outputTitle=label("OUTPUT",12,MINT);outputTitle.setLetterSpacing(.12f);outputTitle.setGravity(Gravity.END);outputHeader.addView(outputTitle,new LinearLayout.LayoutParams(0,-2,1));outputPane.addView(outputHeader);
        outputState=label("Preparing the compiler…",12,MINT);outputState.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);outputPane.addView(outputState);
        ScrollView outputScroll=new ScrollView(this);LinearLayout outputContent=new LinearLayout(this);outputContent.setOrientation(LinearLayout.VERTICAL);outputScroll.addView(outputContent);outputPane.addView(outputScroll,new LinearLayout.LayoutParams(-1,0,1));
        diagnosticsView=outputText();stdoutView=outputText();stderrView=outputText();
        outputContent.addView(label("Diagnostics",11,MUTED));outputContent.addView(diagnosticsView);
        outputContent.addView(label("stdout",11,MUTED));outputContent.addView(stdoutView);
        outputContent.addView(label("stderr",11,MUTED));outputContent.addView(stderrView);
        LinearLayout outputActions=new LinearLayout(this);outputActions.setPadding(0,dp(4),0,0);
        outputActions.addView(compactButton("Runtime details",()->message("Offline C/C++ runtime","Clang 22.1.8, LLD, C17/C++17 headers, libc, libc++ and compiler builtins. Programs run as WebAssembly, not Android native binaries. Input is supplied before running; EOF follows. Run limit: 3 seconds, 64 MiB program memory, 64 KiB output. Virtual files are temporary. Threads, sockets, native GUI, dynamic libraries and C++ exceptions are not supported. Device execution is still under verification.")),new LinearLayout.LayoutParams(0,dp(46),1));
        runAgainButton=compactButton("Run again",this::runCurrent);outputActions.addView(runAgainButton,new LinearLayout.LayoutParams(0,dp(46),1));outputPane.addView(outputActions);
        workspace.addView(outputPane,new FrameLayout.LayoutParams(-1,-1));

        View navigation=bottomNav("editor");
        stack.addView(navigation,new LinearLayout.LayoutParams(-1,-2));
        // Reclaim vertical space when the IME opens or the phone is rotated.
        stack.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            int height=b-t;
            toolbar.setVisibility(height<dp(490)?View.GONE:View.VISIBLE);
            navigation.setVisibility(height<dp(540)?View.GONE:View.VISIBLE);
            fileRow.setVisibility(height<dp(360)?View.GONE:View.VISIBLE);
            tools.setVisibility(height<dp(295)?View.GONE:View.VISIBLE);
        });
        setContentView(root);
        setCompilerState("Checking the offline runtime…",false);
        runButton.setOnClickListener(v->runCurrent());
        compiler=new OfflineCompiler(this,event->{
            String type=event.optString("type");
            if(type.equals("ready"))setCompilerState("Ready to build",true);
            else if(type.equals("phase"))setCompilerState(event.optString("phase")+"…",false);
            else if(type.equals("output")){String stream=event.optString("stream");TextView target=stream.equals("stdout")?stdoutView:stream.equals("stderr")?stderrView:diagnosticsView;if(target!=null&&target.length()<70000)target.append(event.optString("text"));}
            else if(type.equals("result"))setCompilerState(event.isNull("trap")?"Exit status: "+event.optString("exitCode"):"Runtime error: "+event.optString("trap"),compiler!=null&&compiler.isReady());
            else if(type.equals("failure")||type.equals("cancelled"))setCompilerState(type.equals("cancelled")?"Cancelled":event.optString("message"),compiler!=null&&compiler.isReady());
        });
    }
    private void addEditorKey(LinearLayout row,String label,String description,Runnable action) {
        Button key=compactButton(label,action);
        key.setMinWidth(dp(48));
        key.setMinimumWidth(dp(48));
        key.setTypeface(Typeface.MONOSPACE);
        key.setContentDescription(description);
        key.setTooltipText(description);
        key.setTextSize(16);
        key.setTextColor(INK);
        key.setBackground(Design.pressable(this,Design.fill(this,light?0xffedeaf7:0xff261e36,10),0x447c66bc));
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-2,dp(48));
        params.setMarginEnd(dp(5));
        row.addView(key,params);
    }
    private Button compactButton(String text,Runnable action) {
        Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTextSize(12);b.setTextColor(light?0xff0e6e62:0xffb9f4e8);b.setMinHeight(dp(40));b.setPadding(dp(10),0,dp(10),0);
        GradientDrawable background=new GradientDrawable();background.setCornerRadius(dp(12));background.setColor(light?0xffeaf7f4:0xff1a2f4a);background.setStroke(dp(1),light?0x33326f91:0x557ee7f5);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x337ee7f5),background,null));b.setOnClickListener(v->action.run());return b;
    }
    private TextView outputText(){TextView t=label("",13,INK);t.setTypeface(Typeface.MONOSPACE);t.setTextIsSelectable(true);t.setPadding(0,dp(2),0,dp(8));return t;}
    private void setCompilerState(String text,boolean ready) {
        if(editorState!=null)editorState.setText(text);if(outputState!=null)outputState.setText(text);
        if(runButton!=null){runButton.setEnabled(ready);runButton.setAlpha(ready?1f:.6f);}if(runAgainButton!=null)runAgainButton.setEnabled(ready);
    }
    private void textSizeDialog() {
        new AlertDialog.Builder(this).setTitle("Editor text size").setItems(new String[]{"14 sp","16 sp","18 sp","20 sp","24 sp"},(d,w)->{int size=new int[]{14,16,18,20,24}[w];preferences.edit().putInt("font",size).apply();if(editor!=null)editor.setTextSize(size);}).show();
    }
    private void exportCurrent() {
        exportSource=editor==null?scratchSource:String.valueOf(editor.getText());
        try{startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain").putExtra(Intent.EXTRA_TITLE,filename),41);}catch(ActivityNotFoundException e){error(e);}
    }
    private void filesMenu() {
        String[] items=scratch?new String[]{"Open file","New file","Projects","Save scratch as file","Export source","Text size","Compiler self-test"}
                :new String[]{"Open file","New file","Projects","Rename file","Delete file","Save file","Export source","Text size","Compiler self-test"};
        new AlertDialog.Builder(this).setTitle("Files & projects").setItems(items,(dialog,item)->{
            if(item==0)openFileDialog();
            else if(item==1){if(leaveEditor())newFile();}
            else if(item==2){if(leaveEditor())chooseProject();}
            else if(scratch){
                if(item==3)saveScratchAsFile();
                else if(item==4)exportCurrent();
                else if(item==5)textSizeDialog();
                else if(item==6)startActivity(new Intent(this,CompilerDiagnosticsActivity.class));
            }else{
                if(item==3)renameCurrentFile();
                else if(item==4)deleteCurrentFile();
                else if(item==5)saveSource(true);
                else if(item==6)exportCurrent();
                else if(item==7)textSizeDialog();
                else if(item==8)startActivity(new Intent(this,CompilerDiagnosticsActivity.class));
            }
        }).show();
    }
    private void openFileDialog() {
        java.util.List<String> files=store.list();
        if(files.isEmpty()){message("No project files","Create a file from Files & projects. The scratch buffer never requires a file.");return;}
        new AlertDialog.Builder(this).setTitle("Project files · "+project).setItems(files.toArray(new String[0]),(d,w)->{if(leaveEditor())openEditor(files.get(w));}).show();
    }
    private void saveScratchAsFile() {
        EditText input=new EditText(this);input.setSingleLine(true);input.setHint("main.c");input.setText(filename);input.setPadding(dp(24),dp(12),dp(24),dp(12));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Save scratch as file").setMessage("The scratch buffer becomes a project file. Nothing is saved until you confirm.").setView(input).setPositiveButton("Save",null).setNegativeButton("Cancel",null).create();
        dialog.setOnShowListener(d->dialog.getButton(-1).setOnClickListener(v->{String name=input.getText().toString().trim();try{if(store.exists(name)){input.setError("That file already exists");return;}store.write(name,editor==null?scratchSource:String.valueOf(editor.getText()));dialog.dismiss();openEditor(name);}catch(IOException e){input.setError(e.getMessage());}}));dialog.show();
    }
    private void runCurrent() {
        if(editor==null||compiler==null)return;
        String source=String.valueOf(editor.getText());
        if(scratch){scratchSource=source;preferences.edit().putString("scratch_source",source).putString("scratch_file",filename).apply();}
        else if(!saveSource(false))return;
        try{
            org.json.JSONObject files=new org.json.JSONObject();
            int sourceBytes=source.getBytes(StandardCharsets.UTF_8).length;
            if(sourceBytes>1048576)throw new IOException("Build sources exceed 1 MiB");
            files.put(filename,source);
            if(!scratch){
                for(String name:store.list())if(!name.equals(filename)&&(name.endsWith(".h")||name.endsWith(".hpp")||(buildAll!=null&&buildAll.isChecked()))){
                    if(files.length()>=32)throw new IOException("Maximum 32 project files per build");
                    String text=store.read(name);sourceBytes+=text.getBytes(StandardCharsets.UTF_8).length;
                    if(sourceBytes>1048576)throw new IOException("Build sources exceed 1 MiB");
                    files.put(name,text);
                }
            }
            diagnosticsView.setText("");stdoutView.setText("");stderrView.setText("");
            setCompilerState("Compiling…",false);showOutput(true);
            compiler.run(new org.json.JSONObject().put("files",files).put("stdin",stdinInput==null?"":stdinInput.getText().toString()));
        }catch(Exception e){setCompilerState("Could not start",compiler!=null&&compiler.isReady());error(e);}
    }
    private void showOutput(boolean show) {
        if(workspace==null||editorPane==null||outputPane==null||show==outputVisible)return;
        if(show){
            android.view.inputmethod.InputMethodManager keyboard=getSystemService(android.view.inputmethod.InputMethodManager.class);
            if(keyboard!=null)keyboard.hideSoftInputFromWindow(editor.getWindowToken(),0);
        }
        outputVisible=show;int width=workspace.getWidth();
        if(width<=0){editorPane.setVisibility(show?View.GONE:View.VISIBLE);outputPane.setVisibility(show?View.VISIBLE:View.GONE);return;}
        if(show){
            outputPane.setVisibility(View.VISIBLE);outputPane.setTranslationX(width);outputPane.setAlpha(0f);
            editorPane.animate().translationX(-width*.35f).alpha(0f).setDuration(220).withEndAction(()->editorPane.setVisibility(View.GONE)).start();
            outputPane.animate().translationX(0f).alpha(1f).setDuration(260).start();
        }else{
            editorPane.setVisibility(View.VISIBLE);editorPane.setTranslationX(-width*.35f);editorPane.setAlpha(0f);
            editorPane.animate().translationX(0f).alpha(1f).setDuration(220).start();
            outputPane.animate().translationX(width).alpha(0f).setDuration(220).withEndAction(()->outputPane.setVisibility(View.GONE)).start();
        }
    }
    private void chooseProject(){
        java.util.List<String> projects=workspaces.list();projects.add("+ Create project");
        new AlertDialog.Builder(this).setTitle("Your projects").setItems(projects.toArray(new String[0]),(dialog,index)->{
            if(index<projects.size()-1){switchProject(projects.get(index));return;}
            EditText input=new EditText(this);input.setSingleLine(true);input.setHint("MyProject");
            AlertDialog create=new AlertDialog.Builder(this).setTitle("New project").setView(input).setPositiveButton("Create",null).setNegativeButton("Cancel",null).create();
            create.setOnShowListener(d->create.getButton(-1).setOnClickListener(v->{try{String name=input.getText().toString().trim();workspaces.create(name);create.dismiss();switchProject(name);}catch(IOException e){input.setError(e.getMessage());}}));create.show();
        }).show();
    }
    private void switchProject(String name){
        if(!leaveEditor())return;
        try{store=workspaces.open(name);project=name;preferences.edit().putString("project",name).apply();editor=null;dirty=false;java.util.List<String> files=store.list();if(files.isEmpty())openScratchWith("","main.c");else openEditor(files.get(0));}catch(IOException e){error(e);}
    }
    private void newFile() {
        EditText input=new EditText(this); input.setSingleLine(true); input.setHint("example.cpp"); input.setPadding(dp(24),dp(12),dp(24),dp(12));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("New source file").setMessage("Use .c, .cpp, .h, or .hpp. Existing files will not be replaced.").setView(input).setPositiveButton("Create",null).setNegativeButton("Cancel",null).create();
        dialog.setOnShowListener(d->dialog.getButton(-1).setOnClickListener(v->{String name=input.getText().toString().trim();try {if(store.exists(name)) {input.setError("That file already exists");return;}store.write(name,"");dialog.dismiss();openEditor(name);}catch(IOException e){input.setError(e.getMessage());}}));dialog.show();
    }
    private void editSelection(String operation) {
        if(editor==null)return;
        Editable value=editor.getText();
        int a=Math.min(editor.getSelectionStart(),editor.getSelectionEnd());
        int b=Math.max(editor.getSelectionStart(),editor.getSelectionEnd());
        if(a<0||b<0)return;
        android.content.ClipboardManager clip=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
        if(clip==null)return;
        if("Paste".equals(operation)){
            if(clip.hasPrimaryClip()&&clip.getPrimaryClip()!=null&&clip.getPrimaryClip().getItemCount()>0){
                CharSequence pasted=clip.getPrimaryClip().getItemAt(0).coerceToText(this);
                if(pasted!=null)editor.insertKeyText(pasted.toString());
            }
        }else if(b>a){
            clip.setPrimaryClip(ClipData.newPlainText("CodeLab source",value.subSequence(a,b)));
            if("Cut".equals(operation))value.delete(a,b);
        }else message(operation,"Select some source text first.");
    }
    private void renameCurrentFile(){
        if(scratch){saveScratchAsFile();return;}
        if(editor==null||!saveSource(false))return;
        EditText input=new EditText(this);input.setSingleLine(true);input.setText(filename);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Rename file")
            .setView(input).setPositiveButton("Rename",null).setNegativeButton("Cancel",null).create();
        dialog.setOnShowListener(d->dialog.getButton(-1).setOnClickListener(v->{
            try{
                String target=input.getText().toString().trim();
                store.rename(filename,target);
                dialog.dismiss();
                openEditor(target);
            }catch(IOException e){input.setError(e.getMessage());}
        }));
        dialog.show();
    }
    private void deleteCurrentFile(){
        if(scratch){message("Scratch buffer","The scratch buffer is not a project file. Clear the text or save it as a file first.");return;}
        if(editor==null)return;
        new AlertDialog.Builder(this).setTitle("Delete "+filename+"?")
            .setMessage("Delete this saved file from the current project? This cannot be undone.")
            .setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{
                try{
                    handler.removeCallbacks(autosave);
                    store.delete(filename);
                    editor=null;dirty=false;
                    java.util.List<String> files=store.list();
                    if(files.isEmpty())openScratchWith("","main.c");else openEditor(files.get(0));
                }catch(IOException e){error(e);}
            }).show();
    }
    private void highlight(Editable s) {
        if(s.length()>24000) return;
        highlighting=true;
        SyntaxHighlighter.apply(s,light);
        highlighting=false;
    }
    private boolean saveSource(boolean notify) {
        handler.removeCallbacks(autosave); if(editor==null)return true;
        String source=String.valueOf(editor.getText());
        if(scratch){
            scratchSource=source;preferences.edit().putString("scratch_source",source).putString("scratch_file",filename).apply();dirty=false;
            if(saveStatus!=null)saveStatus.setText("Draft saved");if(notify)Toast.makeText(this,"Scratch saved on this device",Toast.LENGTH_SHORT).show();return true;
        }
        try{store.write(filename,source);dirty=false;if(saveStatus!=null)saveStatus.setText(R.string.saved);if(notify)Toast.makeText(this,"Source saved",Toast.LENGTH_SHORT).show();return true;}catch(IOException e){dirty=true;if(saveStatus!=null)saveStatus.setText(R.string.save_failed);if(notify)error(e);return false;}
    }
    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data); if(request!=41||result!=RESULT_OK||data==null||data.getData()==null)return;
        try(OutputStream out=getContentResolver().openOutputStream(data.getData())){if(out==null)throw new IOException("Cannot open export destination");String source=editor==null?exportSource:editor.getText().toString();out.write(source.getBytes(StandardCharsets.UTF_8));Toast.makeText(this,"Source exported",Toast.LENGTH_SHORT).show();}catch(IOException|SecurityException e){error(e);}
    }
    private int completed() {int count=0;int total=LessonScript.lessons(cpp).length;for(int i=0;i<total;i++)if(progress.completed(cpp?"cpp-foundation":"c-foundation",Integer.toString(i)))count++;return count;}

    private void readStory(String key,String heading,String text,boolean code,Runnable finish,Runnable extra,String extraLabel) {
        handler.removeCallbacks(autosave);editor=null;dirty=false;screen="story";readingBack=this::academy;
        preferences.edit().putString("reading_key",key).apply();
        String responseKey=key+":reflection:"+Integer.toHexString(text.hashCode())+":";
        boolean challenge=key.endsWith(":stage:2");
        setContentView(new ReadingView(this,light,heading,text,code,preferences.getInt(key+":offset",-1),
            offset->preferences.edit().putInt(key+":offset",offset).apply(),()->readingBack.run(),()->{
                if(challenge)preferences.edit().putBoolean(responseKey+"done",true).apply();
                finish.run();
            },extra,extraLabel,("intro:history".equals(key)||"history:standalone".equals(key))?R.drawable.language_history:0,
            challenge,new ReadingView.Responses(){
                @Override public boolean answered(int offset){return preferences.contains(responseKey+offset);}
                @Override public void record(int offset,String value){preferences.edit().putString(responseKey+offset,value).apply();}
            }));
    }
    private void foundation(int index) {
        String[] titles={"What is an algorithm?","Algorithms and computers","Representing an algorithm","Decision tables","Pseudocode"};
        String[] files={"algorithm","computer","representations","decision-table","pseudocode"};
        if(index<0||index>=titles.length){programmingIntroduction();return;}
        preferences.edit().putInt("foundation_index",index).apply();
        try{readStory("foundation:"+index,titles[index],asset("foundation/"+files[index]+".txt"),false,()->foundation(index+1),null,"");}catch(IOException e){error(e);}
    }
    private void programmingIntroduction() {
        try{readStory("intro:languages","Programming languages",asset("foundation/programming-languages.txt"),false,this::languageHistory,null,"");}catch(IOException e){error(e);}
    }
    private void languageHistory() {
        try{readStory("intro:history","Meet C and C++",asset("foundation/language-history.txt"),false,this::introductionCheckpoint,null,"");}catch(IOException e){error(e);}
    }
    private RadioGroup practiceChoices(LinearLayout parent,String question,String... options) {
        title(parent,question,19);
        RadioGroup group=new RadioGroup(this);
        for(int i=0;i<options.length;i++) {
            RadioButton button=new RadioButton(this);button.setId(View.generateViewId());button.setTag(i);
            button.setText(options[i]);button.setTextSize(16);button.setTextColor(INK);button.setMinHeight(dp(52));group.addView(button);
        }
        parent.addView(group);return group;
    }
    private int selected(RadioGroup group) {
        RadioButton choice=group.findViewById(group.getCheckedRadioButtonId());
        return choice==null?-1:(Integer)choice.getTag();
    }
    private EditText practiceInput(LinearLayout parent,String hint) {
        EditText input=new EditText(this);input.setTextColor(INK);input.setHintTextColor(MUTED);input.setHint(hint);
        input.setContentDescription(hint);input.setSingleLine(true);input.setMinHeight(dp(52));parent.addView(input);return input;
    }
    private void introductionCheckpoint() { introductionQuestion(Math.min(3,preferences.getInt("intro_question",0))); }
    private void introductionQuestion(int index) {
        String[] questions={"Which statement describes C and C++?","Indentation alone defines a C block. True or false?","A ____ translates source into object code.","Arrange: 1 write source, 2 compile, 3 link."};
        String[][] options={{"They are identical languages.","They are related languages with different rules.","C++ accepts every C program unchanged.","C is another name for machine code."},{"False — braces group statements.","True — indentation groups statements."},{"compiler","linker","editor","loader"},{"1 → 2 → 3","1 → 3 → 2","2 → 1 → 3","3 → 2 → 1"}};
        int[] correct={1,0,0,0};
        String[] reasons={"C and C++ are related, but have distinct rules; valid C is not always valid C++.","Braces delimit a compound statement. Indentation communicates structure to readers.","The compiler produces object code in this workflow; the linker combines objects and libraries.","First write the source, compile it to objects, then link the objects and libraries."};
        preferences.edit().putInt("intro_question",index).apply();
        quizScreen("Introduction · "+(index+1)+" / 4",questions[index],options[index],correct[index],reasons[index],"intro:"+index,()->{
            if(index<3)introductionQuestion(index+1);else{preferences.edit().putBoolean("intro_checkpoint_v1",true).apply();academy();}
        },this::programmingIntroduction);
    }
    private void quizScreen(String title,String question,String[] options,int answer,String reason,String key,Runnable passed,Runnable review) {
        handler.removeCallbacks(autosave);editor=null;dirty=false;screen="quiz";
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(light?0xfffcfcff:0xff203d62);
        root.setPadding(dp(20),dp(12),dp(20),dp(12));root.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(dp(20)+insets.getSystemWindowInsetLeft(),dp(12)+insets.getSystemWindowInsetTop(),dp(20)+insets.getSystemWindowInsetRight(),dp(12)+insets.getSystemWindowInsetBottom());return insets;});
        LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView back=label("‹  Back",16,MINT);back.setMinHeight(dp(48));back.setGravity(Gravity.CENTER_VERTICAL);
        quizBack=()->new AlertDialog.Builder(this)
            .setTitle("Leave this checkpoint?")
            .setMessage("Your choice is saved. Answer correctly to complete the checkpoint.")
            .setNegativeButton("Keep learning",null)
            .setPositiveButton("Leave",(dialog,which)->review.run()).show();
        back.setOnClickListener(v->quizBack.run());
        bar.addView(back,new LinearLayout.LayoutParams(0,-2,1));
        TextView kind=label("CHECKPOINT",11,MUTED);kind.setLetterSpacing(.12f);bar.addView(kind);root.addView(bar);
        root.addView(label(title,14,MUTED));
        RadioGroup choices=practiceChoices(root,question,options);
        String selection=key+":selection";int saved=preferences.getInt(selection,-1);
        if(saved>=0&&saved<choices.getChildCount())choices.check(choices.getChildAt(saved).getId());
        root.addView(new View(this),new LinearLayout.LayoutParams(1,0,1));
        action(root,"Check",true,()->{
            int choice=selected(choices);if(choice<0)return;
            boolean correct=choice==answer;
            boolean firstSuccess=correct&&!preferences.getBoolean(key+":celebrated",false);
            if(firstSuccess)preferences.edit().putBoolean(key+":celebrated",true).apply();
            if(correct && key.equals(lessonKey(activeLesson))){
                progress.complete(courseKey(),Integer.toString(activeLesson));
                if(learningSync!=null)learningSync.sync(progress);
            }
            preferences.edit().putInt(key+":attempts",preferences.getInt(key+":attempts",0)+1).apply();
            String feedback=(correct?"Correct. ":"Review and retry. ")+reason;
            readStory(key+":feedback",correct?"Well understood":"Keep exploring",feedback,false,correct?passed:()->quizScreen(title,question,options,answer,reason,key,passed,review),review,"Review");
            readingBack=()->quizScreen(title,question,options,answer,reason,key,passed,review);
            if(firstSuccess)LearningFeedback.success(this,findViewById(android.R.id.content),preferences.getBoolean("success_sound",true),preferences.getBoolean("success_motion",true));
        });
        Button check=(Button)root.getChildAt(root.getChildCount()-1);check.setEnabled(saved>=0);check.setAlpha(saved>=0?1f:.4f);
        choices.setOnCheckedChangeListener((group,id)->{int chosen=selected(group);preferences.edit().putInt(selection,chosen).apply();check.setEnabled(chosen>=0);check.setAlpha(chosen>=0?1f:.4f);});
        setContentView(root);
    }
    private String courseKey(){return cpp?"cpp-foundation":"c-foundation";}
    private String lessonKey(int index){return courseKey()+":"+index;}
    private void academy() { courseLibrary(false); }

    private void courseLibrary(boolean practice) {
        shell(practice?"practice":"academy","","","");
        LinearLayout switcher=new LinearLayout(this);
        switcher.setPadding(dp(4),dp(4),dp(4),dp(4));
        switcher.setBackground(Design.fill(this,light?0xffeee9f5:0xff211a30,18));
        for(int i=0;i<2;i++){
            boolean labs=i==1, active=labs==practice;
            Button tab=new Button(this);
            tab.setAllCaps(false);
            tab.setText(labs?"Practice":"Lessons");
            tab.setTextSize(15);
            tab.setTextColor(active?INK:MUTED);
            tab.setSelected(active);
            tab.setMinHeight(dp(48));
            tab.setPadding(dp(4),dp(8),dp(4),dp(8));
            tab.setBackground(Design.pressable(this,Design.fill(this,
                    active?(light?Color.WHITE:0xff403155):Color.TRANSPARENT,14),0x338a6ca8));
            tab.setOnClickListener(v->{if(!active)courseLibrary(labs);});
            switcher.addView(tab,new LinearLayout.LayoutParams(0,-2,1));
        }
        content.addView(switcher);
        if(practice){
            section("PRACTICE");
            row(content,"{ }","Code labs","Read, predict and run examples",true,this::codeLabs);
            row(content,"÷","Math into code","Try a worked calculation",true,this::mathLab);
            row(content,"01","Algorithms","Plan a solution step by step",true,()->foundation(0));
            section("YOUR PATH");
            String language=cpp?"C++":"C";
            row(content,"↗","Guided projects","Five projects after "+language+" foundations",true,this::projects);
            row(content,"✓","Achievements",language+" course progress",true,this::achievements);
            row(content,"+","C and C++ history","Where the languages came from",true,this::historyTimeline);
            return;
        }
        boolean introduced=preferences.getBoolean("intro_checkpoint_v1",false);
        if(!introduced)action(content,"Start the introduction",true,this::programmingIntroduction);
        section("FOUNDATIONS");
        courseTile(false);
        courseTile(true);
        if(introduced)action(content,"Review the introduction",false,this::programmingIntroduction);
    }

    private void searchCatalog() {
        LinearLayout layout=new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(16),0,dp(16),0);
        EditText query=new EditText(this);
        query.setSingleLine(true);
        query.setHint("Course, topic or language");
        layout.addView(query);
        ListView results=new ListView(this);
        TextView empty=label("No matching courses or labs",15,MUTED);
        layout.addView(empty);
        layout.addView(results,new LinearLayout.LayoutParams(-1,dp(252)));
        results.setEmptyView(empty);
        Map<String,Runnable> catalog=new LinkedHashMap<>();
        for(boolean language:new boolean[]{false,true}){
            String title=language?"C++ foundations":"C foundations";
            catalog.put(title,()->{
                cpp=language;
                preferences.edit().putBoolean("cpp",cpp).apply();
                courseMap();
            });
        }
        List<LabCatalog.Lab> labs=new ArrayList<>(LabCatalog.math());
        labs.addAll(LabCatalog.code());
        for(LabCatalog.Lab lab:labs){
            String title=lab.title+(lab.cpp?" · C++ lab":" · C lab");
            catalog.put(title,()->showLabs(lab.title,Collections.singletonList(lab),0));
        }
        ArrayAdapter<String> matches=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,new ArrayList<>(catalog.keySet()));
        results.setAdapter(matches);
        query.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence text,int start,int count,int after){}
            public void afterTextChanged(Editable text){}
            public void onTextChanged(CharSequence text,int start,int before,int count){
                String q=text.toString().trim().toLowerCase(Locale.ROOT);
                matches.setNotifyOnChange(false);
                matches.clear();
                for(String title:catalog.keySet()){
                    if(title.toLowerCase(Locale.ROOT).contains(q))matches.add(title);
                }
                matches.notifyDataSetChanged();
            }
        });
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Course library").setView(layout)
            .setNegativeButton("Close",null).create();
        results.setOnItemClickListener((parent,view,position,id)->{
            Runnable open=catalog.get(matches.getItem(position));
            dialog.dismiss();
            if(open!=null)open.run();
        });
        dialog.show();
    }

    private void courseTile(boolean language) {
        String key=language?"cpp-foundation":"c-foundation";
        LessonScript.Lesson[] lessons=LessonScript.lessons(language);
        int count=0;
        int nextLesson=-1;
        for(int i=0;i<lessons.length;i++){
            if(progress.completed(key,Integer.toString(i)))count++;
            else if(nextLesson<0)nextLesson=i;
        }
        LinearLayout tile=panel(false);
        tile.setPadding(dp(16),dp(11),dp(16),dp(10));
        LinearLayout top=new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView badge=label(language?"C++":"C",17,light?0xff5b3f9e:0xffd8c7ff);
        badge.setGravity(Gravity.CENTER);
        badge.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);
        badge.setBackground(iconBadge());
        top.addView(badge,new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout copy=new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setPadding(dp(12),0,0,0);
        TextView name=label(language?"C++ foundations":"C foundations",18,INK);
        name.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        name.setPadding(0,0,0,dp(2));
        copy.addView(name);
        TextView fraction=label(count+" of "+lessons.length+" complete",14,MUTED);
        fraction.setPadding(0,0,0,0);
        copy.addView(fraction);
        top.addView(copy,new LinearLayout.LayoutParams(0,-2,1));
        top.addView(label("›",22,MUTED));
        tile.addView(top);
        courseMeter(tile,count,lessons.length);
        tile.addView(label(nextLesson<0?"Review lessons":"Next · "+lessons[nextLesson].title,14,MUTED));
        tile.setBackground(Design.pressable(this,glass(false),0x338a6ca8));
        tile.setFocusable(true);
        tile.setOnClickListener(v->{
            cpp=language;
            preferences.edit().putBoolean("cpp",cpp).apply();
            courseMap();
        });
    }

    private void courseMeter(LinearLayout parent,int count,int total) {
        View meter=new View(this){
            private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas canvas){
                if(total<1)return;
                float step=getWidth()/(float)total;
                float gap=Math.min(dp(4),step*.2f);
                for(int i=0;i<total;i++){
                    paint.setColor(i<count?MINT:(light?0xffded9ee:0xff493b5d));
                    canvas.drawRoundRect(i*step,0,(i+1)*step-gap,getHeight(),dp(3),dp(3),paint);
                }
            }
        };
        meter.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        meter.setContentDescription(count+" of "+total+" lessons complete");
        LinearLayout.LayoutParams dims=new LinearLayout.LayoutParams(-1,dp(6));
        dims.topMargin=dp(12);
        parent.addView(meter,dims);
    }


    private void courseMap() {
        int resume=Math.max(0,preferences.getInt(courseKey()+":resume",0));
        courseMap(resume/3);
    }

    private void courseMap(int requestedPage) {
        LessonScript.Lesson[] lessons=LessonScript.lessons(cpp);
        int lastPage=(lessons.length-1)/3;
        int page=Math.min(lastPage,Math.max(0,requestedPage));
        boolean introduced=preferences.getBoolean("intro_checkpoint_v1",false);
        String track=cpp?"C++ foundations":"C foundations";
        shell("course","","","");
        LinearLayout summary=panel(true);
        title(summary,track,23);
        int count=completed();
        summary.addView(label(count+" / "+lessons.length+" lessons · "+(100*count/lessons.length)+"% complete",15,MUTED));
        courseMeter(summary,count,lessons.length);
        action(summary,introduced?"Continue":"Start introduction",true,()->{
            if(introduced)lesson(preferences.getInt(courseKey()+":resume",0));
            else programmingIntroduction();
        });
        section("LESSONS "+(page*3+1)+"–"+Math.min((page+1)*3,lessons.length));
        for(int i=page*3;i<Math.min((page+1)*3,lessons.length);i++){
            final int index=i;
            boolean complete=progress.completed(courseKey(),Integer.toString(i));
            boolean available=LearningPath.canOpen(introduced,i,lessons.length,i>0&&progress.completed(courseKey(),Integer.toString(i-1)));
            String detail=complete?"Checkpoint passed":available?"Ready to learn":introduced?"Complete the previous checkpoint":"Complete the introduction";
            if(preferences.getBoolean(lessonKey(i)+":bookmark",false))detail+=" · Bookmarked";
            row(content,complete?"✓":String.valueOf(i+1),lessons[i].title,detail,available,()->{
                if(available)lesson(index);
                else message("Lesson locked",introduced?"Complete the previous checkpoint to open this lesson.":"Pass the introduction checkpoint to open the course.");
            });
        }
        LinearLayout paging=new LinearLayout(this);
        paging.setGravity(Gravity.CENTER_VERTICAL);
        Button previous=compactButton("Previous",()->courseMap(page-1));
        Button next=compactButton("Next",()->courseMap(page+1));
        previous.setEnabled(page>0);
        next.setEnabled(page<lastPage);
        paging.addView(previous,new LinearLayout.LayoutParams(0,dp(48),1));
        TextView index=label((page+1)+" / "+(lastPage+1),14,MUTED);
        index.setGravity(Gravity.CENTER);
        paging.addView(index,new LinearLayout.LayoutParams(dp(72),dp(48)));
        paging.addView(next,new LinearLayout.LayoutParams(0,dp(48),1));
        content.addView(paging);
    }
    private void lesson(int index) {
        LessonScript.Lesson[] lessons=LessonScript.lessons(cpp);
        if(index<0||index>=lessons.length){courseMap();return;}
        boolean previous=index>0 && progress.completed(courseKey(),Integer.toString(index-1));
        if(!LearningPath.canOpen(preferences.getBoolean("intro_checkpoint_v1",false),index,lessons.length,previous)) {
            academy();message("Continue your learning path","Pass the introduction and the preceding lesson checkpoint first. Completed lessons remain open for review.");return;
        }
        activeLesson=index;activeStage=0;
        final String key=lessonKey(index);
        preferences.edit().putInt(courseKey()+":resume",index).apply();
        // Device-wide hint so an offline reminder never names another learner's content.
        settings().edit().putString("resume_hint",lessons[index].title).apply();
        handler.removeCallbacks(autosave);editor=null;dirty=false;screen="lesson";readingBack=this::courseMap;
        final LessonScript.Lesson lesson=lessons[index];
        final android.content.SharedPreferences lessonPreferences=preferences;
        BeatPlayer.Session session=new BeatPlayer.Session(){
            @Override public int beat(){return lessonPreferences.getInt(key+":beat",0);}
            @Override public void beat(int position){lessonPreferences.edit().putInt(key+":beat",position).apply();}
            @Override public boolean answered(int position){return lessonPreferences.getBoolean(key+":answer:"+position,false);}
            @Override public void answered(int position,boolean correct){
                String first = key+":first:"+position;
                android.content.SharedPreferences.Editor edit = lessonPreferences.edit();
                if(!lessonPreferences.contains(first)) edit.putInt(first,correct?1:0);
                if(correct) edit.putBoolean(key+":answer:"+position,true);
                edit.apply();
            }
            @Override public int firstAttempt(int position){return lessonPreferences.getInt(key+":first:"+position,-1);}
            @Override public String prediction(int position){return lessonPreferences.getString(key+":prediction:"+position,"");}
            @Override public void prediction(int position,String value){lessonPreferences.edit().putString(key+":prediction:"+position,value).apply();}
            @Override public long activeMillis(){return lessonPreferences.getLong(key+":active_ms",0);}
            @Override public void addActiveMillis(long duration){lessonPreferences.edit().putLong(key+":active_ms",activeMillis()+duration).apply();}
            @Override public boolean bookmarked(){return lessonPreferences.getBoolean(key+":bookmark",false);}
            @Override public void bookmarked(boolean value){lessonPreferences.edit().putBoolean(key+":bookmark",value).apply();}
            @Override public void openCompiler(String asset,boolean isCpp){
                try{openScratchWith(AssetText.read(MainActivity.this,asset),isCpp?"main.cpp":"main.c");}
                catch(IOException failure){error(failure);}
            }
            @Override public void closed(){courseMap();}
            @Override public void finished(BeatPlayer.Result result){completeLesson(index,lessons,result);}
        };
        setContentView(new BeatPlayer(this,light,lesson,cpp,session));
    }
    /** Reports the real measured checkpoint score and elapsed time, then offers the next step. */
    private void completeLesson(int index,LessonScript.Lesson[] lessons,BeatPlayer.Result result){
        progress.complete(courseKey(),Integer.toString(index));
        if(learningSync!=null)learningSync.sync(progress);
        int nextIndex=Math.min(index+1,lessons.length-1);
        preferences.edit().putInt(courseKey()+":resume",nextIndex).apply();
        String accuracy=result.total==0?"First attempts unavailable":(result.correct*100/result.total)+"%  ("+result.correct+"/"+result.total+" first attempts)";
        String elapsed=formatDuration(result.millis);
        boolean courseDone=completed()==lessons.length;
        String title=courseDone?"Course complete":index+1==lessons.length?"Track complete":"Lesson complete";
        shell("lesson_result","","","");
        title(content,title,28);
        body(content,lessons[index].title);
        section("YOUR RESULTS");
        body(content,"First-attempt accuracy · "+accuracy);
        body(content,"Active study time · "+elapsed);
        if(!courseDone && index+1<lessons.length){
            section("NEXT LESSON");
            body(content,lessons[index+1].title);
            action(content,"Next lesson",true,()->lesson(index+1));
        }else if(courseDone){
            action(content,"Guided projects",true,this::projects);
        }
        action(content,"Course outline",false,this::courseMap);
        LearningFeedback.success(this,content,preferences.getBoolean("success_sound",true),preferences.getBoolean("success_motion",true));
    }
    private static String formatDuration(long millis){
        long seconds=Math.max(0,millis/1000);
        long minutes=seconds/60;
        return String.format(java.util.Locale.ENGLISH,"%d:%02d",minutes,seconds%60);
    }
    private void lessonTools(int index) {
        EditText notes=new EditText(this);notes.setTextSize(16);notes.setMinLines(4);notes.setMaxLines(8);notes.setHint("My prediction and reasoning");notes.setFilters(new InputFilter[]{new InputFilter.LengthFilter(8000)});
        String key=lessonKey(index);notes.setText(preferences.getString(key+":notes",""));
        new AlertDialog.Builder(this).setTitle("Practice notes").setView(notes).setPositiveButton("Save",(d,w)->preferences.edit().putString(key+":notes",notes.getText().toString()).apply()).setNeutralButton(preferences.getBoolean(key+":bookmark",false)?"Unbookmark":"Bookmark",(d,w)->preferences.edit().putBoolean(key+":bookmark",!preferences.getBoolean(key+":bookmark",false)).putString(key+":notes",notes.getText().toString()).apply()).setNegativeButton("Cancel",null).show();
    }
    private void copyLesson(int index) {
        LessonScript.Lesson lesson=LessonScript.lessons(cpp)[index];
        String base=(cpp?"cpp":"c")+"-lesson-"+(index+1),extension=cpp?".cpp":".c",name=base+extension;int n=2;
        try{
            String source=AssetText.read(this,lesson.codeAsset);
            while(store.exists(name))name=base+"-"+(n++)+extension;
            store.write(name,source);openEditor(name);
        }catch(IOException e){error(e);}
    }
    private void achievements() {
        shell("achievements","","Achievements","");
        int total=LessonScript.lessons(cpp).length, done=completed();
        LinearLayout summary=panel(true);
        title(summary,(cpp?"C++":"C")+" foundations",22);
        title(summary,done+" / "+total,34);
        courseMeter(summary,done,total);
        body(summary,done==total?"All lesson checkpoints passed.":"Lessons completed on this device.");
        action(summary,done==total?"Open guided projects":"Continue course",true,()->{
            if(done==total)projects();else courseMap();
        });
        section("CERTIFICATES");
        body(content,"Course progress is separate from certification. Online certificate exams are currently unavailable.");
    }
    private void projects() {
        shell("projects","","Guided projects",(cpp?"C++":"C")+" foundations");
        int total=LessonScript.lessons(cpp).length, done=completed();
        if(done<total){
            LinearLayout summary=panel(true);
            title(summary,"Complete your course",22);
            body(summary,done+" of "+total+" lessons complete. Finish this track to unlock all five projects.");
            courseMeter(summary,done,total);
            action(summary,"Continue course",true,this::courseMap);
            return;
        }
        String[] names={"Calculator","Educational login","Student results","ATM simulator","Library management"};
        String[] ids={"calculator","login","grades","atm","library"};
        for(int i=0;i<names.length;i++){final String id=ids[i],name=names[i];row(content,"›",name,"Project guide",true,()->projectGuide(id,name));}
    }
    private String asset(String path) throws IOException {
        try(InputStream input=getAssets().open(path);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] block=new byte[4096];int length;while((length=input.read(block))!=-1)out.write(block,0,length);
            return out.toString("UTF-8");
        }
    }
    private void projectGuide(String id,String name){
        try {
            readStory(courseKey()+":project:"+id,name,asset("projects/"+id+".txt"),false,
                ()->new AlertDialog.Builder(this).setTitle(name)
                    .setItems(new String[]{"Open starter","Open reference","Project list"},(dialog,choice)->{
                        if(choice==2)projects();else copyAsset(id,choice==0);
                    }).show(),null,"");
            readingBack=this::projects;
        } catch(IOException error){error(error);}
    }
    private void copyAsset(String id,boolean starter){
        String extension=cpp?".cpp":".c",base=id+(starter?"-starter":"-reference"),name=base+extension;int suffix=2;
        try{while(store.exists(name))name=base+"-"+(suffix++)+extension;store.write(name,asset("projects/"+id+(starter?"-starter":"")+extension));openEditor(name);}catch(IOException e){error(e);}
    }
    private void mathLab() {
        showLabs("Math into code",LabCatalog.math(),0);
    }
    private void codeLabs() {
        showLabs("Code examples",LabCatalog.code(),0);
    }
    private void showLabs(String title,java.util.List<LabCatalog.Lab> labs,int page){
        shell("labs","",title,"");
        Runnable contents=()->showLabs(title,labs,page);
        int end=Math.min(labs.size(),(page+1)*4);
        for(LabCatalog.Lab lab:labs.subList(page*4,end)){
            row(content,lab.cpp?"C++":"C",lab.title,"Worked example",true,()->{
                readStory("lab:"+lab.title,lab.title,lab.summary,false,()->{
                    readStory("source:"+lab.title,lab.title,lab.source,true,()->predictLab(lab),null,"");
                    readingBack=contents;
                },null,"");
                readingBack=contents;
            });
        }
        LinearLayout paging=new LinearLayout(this);
        Button earlier=compactButton("Previous",()->showLabs(title,labs,page-1));
        Button later=compactButton("Next",()->showLabs(title,labs,page+1));
        earlier.setEnabled(page>0);
        later.setEnabled(end<labs.size());
        paging.addView(earlier,new LinearLayout.LayoutParams(0,dp(48),1));
        paging.addView(later,new LinearLayout.LayoutParams(0,dp(48),1));
        content.addView(paging);
    }
    private void predictLab(LabCatalog.Lab lab){
        EditText prediction=new EditText(this);
        prediction.setHint("What output do you expect?");
        prediction.setMaxLines(3);
        String key="prediction:"+lab.title;
        prediction.setText(preferences.getString(key,""));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Predict the output")
            .setView(prediction).setPositiveButton("Open compiler",null).setNegativeButton("Back",null).create();
        dialog.setOnShowListener(ignored->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String answer=prediction.getText().toString().trim();
            if(answer.isEmpty()){prediction.setError("Enter your prediction first");return;}
            preferences.edit().putString(key,answer).apply();
            dialog.dismiss();
            openScratchWith(lab.source,lab.cpp?"main.cpp":"main.c");
        }));
        dialog.show();
    }
    private void historyTimeline() {
        readHistory();
    }
    private void readHistory() {
        try {
            readStory("history:standalone","C and C++: history and purpose",asset("foundation/language-history.txt"),false,this::academy,null,"");
            readingBack=this::academy;
        } catch(IOException e){error(e);}
    }
    private void readGuide(String title,String path){
        try{
            readStory("guide:"+path,title,asset(path),false,()->lesson(activeLesson),null,"");
            readingBack=()->lesson(activeLesson);
        }catch(IOException e){error(e);}
    }
    private void mathProblems(){mathLab();}

}
