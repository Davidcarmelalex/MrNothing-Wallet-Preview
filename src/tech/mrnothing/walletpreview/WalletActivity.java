package tech.mrnothing.walletpreview;

import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import android.text.InputType;
import org.json.*;
import java.net.*;
import java.io.*;
import java.math.*;
import java.text.*;
import java.util.*;
import java.util.concurrent.*;

public final class WalletActivity extends Activity {
 static final String MRN="0xbd4dbDC7Fbb67120299aA610E1f38db3B7ECab02", USDC="0x833589fCD6eDb6E08f4c7C32D4f71b54bdA02913";
 static final String BASE=ReadOnlyBalances.BASE_ENDPOINTS[0];
 static final int BG=0xfff7f7fb,INK=0xff171625, MUTED=0xff57566e, PRIMARY=0xff4838db, WHITE=Color.WHITE;
 static final String[][] NET={
 {"Base","8453","ETH",BASE},{"Ethereum","1","ETH","https://ethereum-rpc.publicnode.com"},
 {"Arbitrum One","42161","ETH","https://arbitrum-one-rpc.publicnode.com"},{"Optimism","10","ETH","https://optimism-rpc.publicnode.com"},
 {"Polygon","137","POL","https://polygon-bor-rpc.publicnode.com"},{"BNB Smart Chain","56","BNB","https://bsc-rpc.publicnode.com"},
 {"Avalanche C-Chain","43114","AVAX","https://avalanche-c-chain-rpc.publicnode.com"}};
 final ExecutorService workers=Executors.newFixedThreadPool(6);
 LinearLayout root,content,body; TextView heroAddress, status, mrn,eth,usdc; TextView[] chains=new TextView[7];
 String address=""; int generation=0; boolean networkView=false, checked=false; int received, failures;
 final String[] vals=new String[10];
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 TextView label(String t,float size,int c,boolean b){TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(c);v.setTypeface(Typeface.create("sans-serif",b?Typeface.BOLD:Typeface.NORMAL));v.setLineSpacing(dp(2),1f);return v;}
 GradientDrawable shape(int color,int rad){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(rad));return d;}
 LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 void gap(LinearLayout l,int n){Space v=new Space(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
 TextView button(String t,boolean strong,Runnable run){TextView v=label(t,14,strong?WHITE:PRIMARY,true);v.setGravity(Gravity.CENTER);v.setMinHeight(dp(48));v.setPadding(dp(12),dp(10),dp(12),dp(10));v.setBackground(shape(strong?PRIMARY:0xffeeebff,15));v.setFocusable(true);v.setOnClickListener(w->run.run());return v;}
 void pair(LinearLayout l,TextView x,TextView y){LinearLayout r=row();r.addView(x,new LinearLayout.LayoutParams(0,-2,1));Space s=new Space(this);r.addView(s,new LinearLayout.LayoutParams(dp(10),1));r.addView(y,new LinearLayout.LayoutParams(0,-2,1));l.addView(r);}
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
 address=b==null?"":b.getString("addr",""); Arrays.fill(vals,"—"); draw(); if(valid(address))refresh();}
 @Override public void onSaveInstanceState(Bundle b){b.putString("addr",address);super.onSaveInstanceState(b);}
 @Override protected void onDestroy(){workers.shutdownNow();super.onDestroy();}
 void draw(){
 root=column();root.setBackgroundColor(BG);root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
 LinearLayout header=row();header.setPadding(dp(20),dp(11),dp(20),dp(10));ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.mrn);logo.setContentDescription("MrNothing");header.addView(logo,new LinearLayout.LayoutParams(dp(36),dp(36)));TextView name=label("MrNothing Wallet",19,INK,true);name.setPadding(dp(10),0,0,0);header.addView(name,new LinearLayout.LayoutParams(0,-2,1));header.addView(label("PREVIEW",10,PRIMARY,true));root.addView(header);
 ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));body=column();body.setPadding(dp(20),dp(4),dp(20),dp(24));scroll.addView(body);
 if(!networkView)portfolio();else networkList();
 LinearLayout nav=column();nav.setPadding(dp(20),dp(6),dp(20),dp(10));nav.setBackgroundColor(WHITE);pair(nav,button("Portfolio",!networkView,()->{networkView=false;draw();}),button("Networks",networkView,()->{networkView=true;draw();}));root.addView(nav);
 setContentView(root);update();
 }
 void portfolio(){
 LinearLayout hero=column();hero.setPadding(dp(22),dp(20),dp(22),dp(20));
 GradientDrawable gradient=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff23185c,0xff4b35cd});gradient.setCornerRadius(dp(26));hero.setBackground(gradient);body.addView(hero);
 hero.addView(label("READ-ONLY  /  BASE + EVM",12,0xffd9d3ff,true));gap(hero,7);hero.addView(label("Your portfolio",32,WHITE,true));gap(hero,8);
 heroAddress=label("",14,0xffe9e4ff,false);hero.addView(heroAddress);gap(hero,15);hero.addView(button(valid(address)?"Change address":"Add public address",false,this::askAddress));gap(body,18);
 TextView h=label("Assets",23,INK,true);body.addView(h);gap(body,6);
 status=label("",13,MUTED,false);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);body.addView(status);gap(body,10);
 mrn=asset("MrNothing","MRN  ·  Base","MR",0xff1b1728,R.drawable.mrn);
 eth=asset("Ether","ETH  ·  Base gas","Ξ",0xff493bd3,0);
 usdc=asset("USD Coin","USDC  ·  Base","$",0xff1462c2,0);
 gap(body,9);pair(body,button("Refresh",false,()->{if(valid(address))refresh();else askAddress();}),button("View on BaseScan",false,()->{if(valid(address))open("https://basescan.org/address/"+address);else askAddress();}));
 gap(body,18);TextView note=label("Read-only balances. This app cannot buy, swap, bridge, or sign transactions. Balance lookups send only the public address to the listed networks’ RPC providers.",12,MUTED,false);body.addView(note);
 }
 void networkList(){
 body.addView(label("Networks",29,INK,true));gap(body,7);body.addView(label("Native balances on seven EVM networks",14,MUTED,false));gap(body,14);
 for(int i=0;i<NET.length;i++)chains[i]=asset(NET[i][0],NET[i][2],"•",PRIMARY,0);
 gap(body,12);body.addView(button("Refresh balances",true,()->{if(valid(address))refresh();else askAddress();}));
 }
 TextView asset(String title,String sub,String glyph,int color,int image){
 LinearLayout card=row();card.setPadding(dp(12),dp(12),dp(12),dp(12));card.setBackground(shape(WHITE,17));card.setMinimumHeight(dp(68));
 if(image!=0){ImageView i=new ImageView(this);i.setImageResource(image);card.addView(i,new LinearLayout.LayoutParams(dp(38),dp(38)));}else{TextView i=label(glyph,20,WHITE,true);i.setGravity(Gravity.CENTER);i.setBackground(shape(color,19));card.addView(i,new LinearLayout.LayoutParams(dp(38),dp(38)));}
 LinearLayout names=column();names.setPadding(dp(10),0,dp(6),0);names.addView(label(title,15,INK,true));names.addView(label(sub,12,MUTED,false));card.addView(names,new LinearLayout.LayoutParams(0,-2,1));
 TextView val=label("—",14,INK,true);val.setGravity(Gravity.END);val.setMaxWidth(dp(150));card.addView(val,new LinearLayout.LayoutParams(-2,-2));body.addView(card);gap(body,7);return val;
 }
 void askAddress(){
  final EditText input=new EditText(this);input.setSingleLine();input.setText(address);input.setHint("0x…");input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(42)});
  LinearLayout pad=column();pad.setPadding(dp(22),0,dp(22),0);pad.addView(label("Use a public address only. Never enter a recovery phrase.",14,MUTED,false));pad.addView(input);
  AlertDialog a=new AlertDialog.Builder(this).setTitle("Add public address").setView(pad).setNegativeButton("Cancel",null).setPositiveButton("View balances",null).create();a.show();
  a.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{String value=input.getText().toString().trim();if(!valid(value)){input.setError("Enter a 42-character EVM address");return;}address=value;a.dismiss();draw();refresh();});input.requestFocus();if(a.getWindow()!=null)a.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
 }
 static boolean valid(String a){return a.matches("0x[0-9A-Fa-f]{40}");}
 void refresh(){
  final int g=++generation;final String a=address;received=0;failures=0;checked=false;Arrays.fill(vals,"Loading…");update();
  for(int i=1;i<NET.length;i++){final int ix=i;workers.execute(()->{
    String[] net=NET[ix];try{
     String n=ReadOnlyBalances.read(new String[]{net[3]},Integer.parseInt(net[1]),"eth_getBalance",balanceArgs(a), WalletActivity::rpc);
     post(g,ix+3,ReadOnlyBalances.format(n,18,net[2]),false);
    }catch(Exception e){post(g,ix+3,ReadOnlyBalances.UNAVAILABLE,true);}
  });}
  for(int i=0;i<3;i++){final int j=i;workers.execute(()->{try{
   String result=ReadOnlyBalances.read(ReadOnlyBalances.BASE_ENDPOINTS,8453,
       j==1?"eth_getBalance":"eth_call",j==1?balanceArgs(a):tokenArgs(j==0?MRN:USDC,a),WalletActivity::rpc);
   String value=ReadOnlyBalances.format(result,j==2?6:18,j==0?"MRN":j==1?"ETH":"USDC");
   post(g,j,value,false);
   if(j==1)post(g,3,value,false);
  }catch(Exception e){
    post(g,j,ReadOnlyBalances.UNAVAILABLE,true);
    if(j==1)post(g,3,ReadOnlyBalances.UNAVAILABLE,true);
  }});}
 }
 static String balanceArgs(String a){return new JSONArray().put(a).put("latest").toString();}
 static String tokenArgs(String token,String a) throws JSONException{
  String data="0x70a08231"+String.format(Locale.ROOT,"%64s",a.substring(2)).replace(' ','0');
  return new JSONArray().put(new JSONObject().put("to",token).put("data",data)).put("latest").toString();
 }
 void post(int g,int ix,String value,boolean failed){runOnUiThread(()->{if(g!=generation || isFinishing() || isDestroyed())return;vals[ix]=value;received++;if(failed)failures++;checked=received==10;update();});}
 void update(){if(!networkView){heroAddress.setText(valid(address)?address.substring(0,8)+"…"+address.substring(38)+"   ·   Public address":"Track any public address. Nothing to sign.");status.setText(!valid(address)?"Add a public address to see live balances.":!checked?"Reading live balances…":failures>0?"Some balances are unavailable. Tap Refresh to retry.":"Live balances loaded.");mrn.setText(vals[0]);eth.setText(vals[1]);usdc.setText(vals[2]);}else for(int i=0;i<7;i++)chains[i].setText(vals[i+3]);}
 static String rpc(String url,String method,String args)throws Exception{
  HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(2800);c.setReadTimeout(3300);c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");
  try{byte[] bytes=new JSONObject().put("jsonrpc","2.0").put("id",1).put("method",method).put("params",new JSONArray(args)).toString().getBytes("UTF-8");
   try(OutputStream o=c.getOutputStream()){o.write(bytes);}if(c.getResponseCode()!=200)throw new IOException("Network unavailable");
   ByteArrayOutputStream b=new ByteArrayOutputStream();try(InputStream s=c.getInputStream()){byte[] buf=new byte[4096];int n;while((n=s.read(buf))!=-1){if(b.size()+n>65536)throw new IOException("Oversized response");b.write(buf,0,n);}}
   JSONObject res=new JSONObject(b.toString("UTF-8"));if(res.has("error"))throw new IOException("Read failed");String value=res.getString("result");if(!value.matches("0x[0-9a-fA-F]{1,64}"))throw new IOException("Invalid result");return value;
  }finally{c.disconnect();}
 }
 void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE));}catch(ActivityNotFoundException e){Toast.makeText(this,"No browser installed",Toast.LENGTH_SHORT).show();}}
}
