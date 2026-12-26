package com.zamcan.codelab;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.ComponentActivity;
import io.appwrite.coroutines.CoroutineCallback;
import io.appwrite.enums.OAuthProvider;

/** CodeLab-branded introduction, followed by the genuine Google/Appwrite browser flow. */
public final class GoogleSignInActivity extends ComponentActivity {
    private boolean inFlight;

    @Override public void onCreate(Bundle savedInstanceState) {
        boolean light=AppAppearance.isLight(this);
        if(light)setTheme(R.style.AppThemeLight);
        super.onCreate(savedInstanceState);
        if(savedInstanceState!=null && savedInstanceState.getBoolean("in_flight")){finish();return;}
        getWindow().setStatusBarColor(Design.bg(light));
        getWindow().setNavigationBarColor(Design.bg(light));
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        scroll.setBackgroundColor(Design.bg(light));
        LinearLayout pane=new LinearLayout(this);pane.setOrientation(LinearLayout.VERTICAL);pane.setGravity(Gravity.CENTER);
        pane.setPadding(Design.dp(this,24),Design.dp(this,24),Design.dp(this,24),Design.dp(this,24));
        scroll.addView(pane,new ScrollView.LayoutParams(-1,-2));
        ImageView mark=new ImageView(this);mark.setImageResource(R.drawable.ic_codelab_brand);mark.setContentDescription("CodeLab logo");
        pane.addView(mark,new LinearLayout.LayoutParams(Design.dp(this,80),Design.dp(this,80)));
        TextView title=Design.text(this,"Sign in to CodeLab",28,Design.ink(light),true);title.setGravity(Gravity.CENTER);title.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));title.setPadding(0,Design.dp(this,16),0,Design.dp(this,10));pane.addView(title);
        TextView body=Design.text(this,"Keep your C and C++ learning progress associated with your Google account. You can continue as a guest and switch later without losing your work.",16,Design.muted(light),false);body.setGravity(Gravity.CENTER);pane.addView(body);
        TextView explanation=Design.text(this,"Google handles account selection in the browser. You may see appwrite.io because Appwrite securely manages CodeLab's account session; we never ask for your Google password.",13,Design.muted(light),false);
        explanation.setGravity(Gravity.CENTER);explanation.setPadding(0,Design.dp(this,12),0,Design.dp(this,16));pane.addView(explanation);
        Button google=Design.primary(this,light,"Continue with Google");pane.addView(google,new LinearLayout.LayoutParams(-1,-2));
        Button guest=Design.ghost(this,light,"Continue as guest");LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=Design.dp(this,10);pane.addView(guest,lp);
        TextView status=Design.text(this,"",14,Design.accent(this,light),false);status.setGravity(Gravity.CENTER);status.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);pane.addView(status);
        google.setOnClickListener(v->{
            if(inFlight)return;inFlight=true;google.setEnabled(false);guest.setEnabled(false);status.setText("Opening Google securely...");
            getSharedPreferences("academy",MODE_PRIVATE).edit().putBoolean("guest_mode",false).putBoolean("guest_entered",true).apply();
            CodeLabAccount.shared(this).service().createOAuth2Session(
                this, OAuthProvider.GOOGLE, null, null, null,
                new CoroutineCallback<>((result,error)->runOnUiThread(()->{
                    if(isFinishing()||isDestroyed())return;
                    if(error!=null){getSharedPreferences("academy",MODE_PRIVATE).edit().putBoolean("guest_mode",true).apply();Toast.makeText(this,"Google sign-in did not finish. You can continue offline.",Toast.LENGTH_LONG).show();}
                    finish();
                })));
        });
        guest.setOnClickListener(v->{getSharedPreferences("academy",MODE_PRIVATE).edit().putBoolean("guest_mode",true).putBoolean("guest_entered",true).apply();finish();});
        LearningFeedback.configureClicks(scroll,getSharedPreferences("academy",MODE_PRIVATE).getBoolean("click_sounds",true));
        setContentView(scroll);
    }
    @Override protected void onSaveInstanceState(Bundle out){out.putBoolean("in_flight",inFlight);super.onSaveInstanceState(out);}
}