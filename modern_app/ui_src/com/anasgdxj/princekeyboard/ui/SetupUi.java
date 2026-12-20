package com.anasgdxj.princekeyboard.ui;
import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
/** Setup presentation only. SwitchLangActivity retains all legacy listeners and state. */
public final class SetupUi {
 private static final int BG=Color.rgb(11,18,32), SURFACE=Color.rgb(18,29,48), RAISED=Color.rgb(27,41,64), GOLD=Color.rgb(213,181,109), FG=Color.rgb(244,240,230), MUTED=Color.rgb(174,184,200);
 private SetupUi(){}
 public static View create(Activity a){
  if(a==null)throw new IllegalArgumentException("SetupUi requires Activity");
  a.getWindow().setStatusBarColor(BG); a.getWindow().setNavigationBarColor(BG);
  LinearLayout root=linear(a,0x7f080069,1); root.setBackgroundColor(BG); root.setPadding(dp(a,16),dp(a,8),dp(a,16),dp(a,8));
  LinearLayout top=linear(a,0x7f08006a,0); top.setGravity(Gravity.CENTER_VERTICAL); top.setPadding(dp(a,8),dp(a,4),dp(a,8),dp(a,4)); top.setBackground(round(SURFACE,dp(a,16)));
  top.addView(image(a,0x7f080044,android.R.drawable.ic_menu_close_clear_cancel,"إغلاق"),new LinearLayout.LayoutParams(dp(a,40),dp(a,40)));
  TextView title=text(a,0x7f080062,"إعداد كيبورد البرنس أنس",18,FG,true); title.setGravity(Gravity.CENTER);
  top.addView(title,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));
  top.addView(image(a,0x7f080046,android.R.drawable.ic_media_next,"متابعة"),new LinearLayout.LayoutParams(dp(a,40),dp(a,40)));
  root.addView(top,new LinearLayout.LayoutParams(-1,dp(a,56)));
  LinearLayout body=linear(a,0x7f08006b,1); LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,0,1f); bp.topMargin=dp(a,12); bp.bottomMargin=dp(a,10); root.addView(body,bp);
  ScrollView scroll=new ScrollView(a); scroll.setFillViewport(true); scroll.setVerticalScrollBarEnabled(false); body.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
  LinearLayout card=linear(a,0x7f080064,1); card.setGravity(Gravity.CENTER_HORIZONTAL); card.setPadding(dp(a,18),dp(a,16),dp(a,18),dp(a,18)); card.setBackground(round(SURFACE,dp(a,22))); scroll.addView(card,new ScrollView.LayoutParams(-1,-2));
  ImageView logo=image(a,0x7f080049,0,"شعار كيبورد البرنس أنس"); logo.setImageBitmap(BrandMark.create()); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(a,112),dp(a,112)); lp.bottomMargin=dp(a,12); card.addView(logo,lp);
  TextView h=text(a,View.NO_ID,"خطوتان لتفعيل لوحة المفاتيح",19,FG,true); h.setGravity(Gravity.CENTER); card.addView(h,match());
  TextView hint=text(a,View.NO_ID,"فعّل الكيبورد من إعدادات النظام، ثم اختره للبدء بالكتابة.",13,MUTED,false); hint.setGravity(Gravity.CENTER); hint.setPadding(dp(a,4),dp(a,8),dp(a,4),dp(a,14)); card.addView(hint,match());
  card.addView(button(a,0x7f080035,"١. تفعيل لوحة المفاتيح"),buttonParams(a,12));
  card.addView(button(a,0x7f0800aa,"٢. اختيار كيبورد البرنس أنس"),buttonParams(a,8));
  Button help=button(a,0x7f0800c6,"دليل الاستخدام والمساعدة"); help.setTextSize(13); card.addView(help,buttonParams(a,8));
  CheckBox remember=new CheckBox(a); remember.setId(0x7f0800c7); remember.setText("عدم إظهار صفحة الإعداد مرة أخرى"); remember.setTextColor(FG); remember.setTextSize(13); remember.setButtonTintList(android.content.res.ColorStateList.valueOf(GOLD)); remember.setPadding(dp(a,8),dp(a,12),dp(a,8),dp(a,8)); card.addView(remember,match());
  LinearLayout divider=linear(a,0x7f080066,0); divider.setBackgroundColor(GOLD); root.addView(divider,new LinearLayout.LayoutParams(-1,dp(a,1)));
  LinearLayout footer=linear(a,0x7f080065,0); footer.setGravity(Gravity.CENTER); footer.addView(text(a,0x7f08004a,"Prince Anas Keyboard",12,MUTED,true),match()); root.addView(footer,new LinearLayout.LayoutParams(-1,dp(a,42)));
  KeyboardDesignSystem.animateOnEnter(root);
  return root;
 }
 private static LinearLayout linear(Activity a,int id,int orientation){LinearLayout v=new LinearLayout(a);v.setId(id);v.setOrientation(orientation);v.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);return v;}
 private static ImageView image(Activity a,int id,int drawable,String desc){if(desc!=null&&desc.contains("شعار")){ImageView logo=new ImageView(a);logo.setId(id);logo.setScaleType(ImageView.ScaleType.FIT_CENTER);logo.setContentDescription(desc);return logo;}PrinceIconView v=new PrinceIconView(a,PrinceIconView.iconForDescription(desc));v.setId(id);v.setScaleType(ImageView.ScaleType.FIT_CENTER);v.setContentDescription(desc);return v;}
 private static TextView text(Activity a,int id,String s,float size,int color,boolean bold){TextView v=new TextView(a);if(id!=View.NO_ID)v.setId(id);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setTypeface(Typeface.create("sans-serif",bold?1:0));v.setTextDirection(View.TEXT_DIRECTION_RTL);return v;}
 private static Button button(Activity a,int id,String s){Button v=new Button(a);v.setId(id);v.setText(s);v.setAllCaps(false);v.setTextSize(15);v.setTextColor(FG);v.setTypeface(Typeface.DEFAULT_BOLD);v.setMinHeight(dp(a,50));v.setBackground(round(RAISED,dp(a,14)));return v;}
 private static LinearLayout.LayoutParams buttonParams(Activity a,int top){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(a,52));p.topMargin=dp(a,top);return p;}
 private static LinearLayout.LayoutParams match(){return new LinearLayout.LayoutParams(-1,-2);}
 private static GradientDrawable round(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(r);d.setStroke(1,GOLD);return d;}
 private static int dp(Activity a,int n){return Math.round(n*a.getResources().getDisplayMetrics().density);}
}