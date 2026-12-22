package com.xlrrr8.pycore;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.text.style.*;
import android.view.*;
import android.widget.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.*;
import org.json.*;

public class Main extends Activity {
    static final int BG=0xff101019, CARD=0xff1c1c2b, WHITE=0xfff6f4ff,
        DIM=0xffb6b4cc, PURPLE=0xffb99aff, GREEN=0xff75e7bb;
    SharedPreferences prefs;
    static final int PER_TOPIC=200;
    JSONArray bank,topics,practice;

    int first(int topic){return bank.length()+topic*PER_TOPIC;}
    int topicOf(int question){return (question-bank.length())/PER_TOPIC;}
    int nextPractice(int from){
        if(from<bank.length())return (from+1)%bank.length();
        int base=first(topicOf(from));
        for(int offset=1;offset<=PER_TOPIC;offset++){
            int candidate=base+(from-base+offset)%PER_TOPIC;
            if(!prefs.contains("p"+candidate))return candidate;
        }
        return -1;
    }
    JSONArray readAsset(String file){
        try(Scanner s=new Scanner(getAssets().open(file),"UTF-8")){
            return new JSONArray(s.useDelimiter("\\A").next());
        }catch(Exception e){throw new IllegalStateException(file,e);}
    }
    JSONArray practiceAt(int question){
        if(question<bank.length())return bank.optJSONArray(question);
        int topic=topicOf(question),pos=question-first(topic);
        return readAsset("topic"+topic+"_"+(pos/50)+".json").optJSONArray(pos%50);
    }
    void library(){
        text(body,"Choose a topic",22,WHITE,true);
        text(body,"200 questions each  ·  Unrated",15,DIM,false);
        Map<String,?> saved=prefs.getAll();
        for(int j=0;j<topics.length();j++){
            int base=first(j),count=0,unfinished=-1;
            for(int n=0;n<PER_TOPIC;n++){
                if(saved.containsKey("p"+(base+n)))count++;
                else if(unfinished<0)unfinished=base+n;
            }
            int resume=unfinished<0?base:unfinished;
            TextView row=button(topics.optString(j)+"    ·    "+count+" / "+PER_TOPIC,false,()->open(1,resume));
            if(count==PER_TOPIC)row.setTextColor(GREEN);
        }
        text(body,"Classic puzzles",22,WHITE,true);
    }
    LinearLayout body;
    ScrollView scroll;
    int tab, index, choice=-1;
    long day;
    JSONArray daily;
    int rating(){return prefs.getInt("rating",1000);}
    int before(){return prefs.getInt("start"+day,rating());}
    boolean legacy(){return prefs.contains("d"+day) && !prefs.contains("start"+day);}
    String change(){
        int delta=prefs.getInt("delta"+day,0);
        return (delta>=0?"+":"")+delta+" today";
    }
    JSONArray loadDaily(){
        if(legacy())return bank.optJSONArray(Math.floorMod((int)day-20809,bank.length()));
        int date=(int)day-20809;
        // Preserve the question already attempted on 0.2.0.
        boolean previous=prefs.contains("start"+day) && !prefs.contains("expanded"+day);
        int pos=Math.floorMod(date,8192);
        int slot=previous?Math.floorMod(date,4096)
            :(pos%2==0?4096+pos/2:(pos/2+512)%4096);
        return readAsset("daily"+Rating.tier(before())+"_"+(slot/64)+".json").optJSONArray(slot%64);
    }
    boolean hint;
    String message="";

    public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=getSharedPreferences("progress",0);
        bank=readAsset("puzzles.json");
        topics=readAsset("topics.json");
        getWindow().setBackgroundDrawable(new ColorDrawable(BG));
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setOnApplyWindowInsetsListener((v,w)->{
            v.setPadding(w.getSystemWindowInsetLeft(),w.getSystemWindowInsetTop(),
                w.getSystemWindowInsetRight(),w.getSystemWindowInsetBottom());
            return w.consumeSystemWindowInsets();
        });
        scroll=new ScrollView(this);
        body=new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18),dp(8),dp(18),dp(20));
        scroll.addView(body);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout nav=new LinearLayout(this);
        nav.setBackgroundColor(CARD);
        root.addView(nav);
        for(int i=0;i<3;i++){
            int n=i;
            TextView t=text(nav,new String[]{"Daily","Practice","Progress"}[i],15,DIM,true);
            t.setGravity(Gravity.CENTER);
            t.setLayoutParams(new LinearLayout.LayoutParams(0,dp(58),1));
            t.setOnClickListener(v->open(n,-1));
        }
        setContentView(root);
        open(0,-1);
    }

    protected void onResume(){
        super.onResume();
        if(day!=LocalDate.now().toEpochDay())open(0,-1);
    }
    int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    TextView text(LinearLayout parent,CharSequence s,int size,int color,boolean bold){
        TextView t=new TextView(this);
        t.setText(s); t.setTextColor(color); t.setTextSize(size);
        t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",0));
        t.setPadding(0,dp(5),0,dp(5));
        parent.addView(t,new LinearLayout.LayoutParams(-1,-2));
        return t;
    }
    void box(View t,int fill,int stroke){
        GradientDrawable g=new GradientDrawable();
        g.setColor(fill);g.setCornerRadius(dp(15));g.setStroke(dp(1),stroke);
        t.setBackground(g); t.setPadding(dp(16),dp(13),dp(16),dp(13));
        ((LinearLayout.LayoutParams)t.getLayoutParams()).topMargin=dp(10);
    }
    TextView button(String s,boolean active, Runnable action){
        TextView t=text(body,s,16,active?BG:WHITE,true);
        box(t,active?PURPLE:CARD,active?PURPLE:0xff353548);
        t.setMinHeight(dp(50));t.setGravity(Gravity.CENTER_VERTICAL);
        t.setOnClickListener(v->action.run());
        return t;
    }
    void open(int page,int puzzle){
        tab=page;day=LocalDate.now().toEpochDay();
        index=page==0?0:puzzle;
        if(page==0)daily=loadDaily();
        if(page==1 && index>=0)practice=practiceAt(index);
        choice=-1;hint=false;message="";
        render();scroll.scrollTo(0,0);
    }
    int streak(){
        long d=day;int count=0;
        if(!prefs.contains("d"+d))d--;
        while(prefs.contains("d"+d--))count++;
        return count;
    }
    void render(){
        body.removeAllViews();
        LinearLayout nav=(LinearLayout)((LinearLayout)scroll.getParent()).getChildAt(1);
        for(int j=0;j<3;j++)((TextView)nav.getChildAt(j)).setTextColor(tab==j?PURPLE:DIM);
        LinearLayout bar=new LinearLayout(this);
        body.addView(bar);
        TextView brand=text(bar," Pycore",24,WHITE,true);
        brand.setCompoundDrawables(getDrawableIcon(),null,null,null);
        brand.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        TextView count=text(bar,"✦  "+streak()+" day streak",14,0xffffbb80,true);
        count.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView hero=text(body,new String[]{"Daily puzzle","Practice","Progress"}[tab],27,WHITE,true);
        box(hero,CARD,CARD);
        hero.setBackground(new Landscape());
        hero.setMinHeight(dp(100));hero.setGravity(Gravity.CENTER_VERTICAL);
        if(tab==2){
            int tier=Rating.tier(rating());
            TextView score=text(body,rating()+"   ·   "+Rating.LEVEL[tier],24,PURPLE,true);
            box(score,CARD,0xff493b65);
            if(prefs.contains("delta"+day))text(body,change(),16,PURPLE,true);
            text(body,tier==3?"Highest difficulty unlocked":"Next level   ·   "+Rating.LEVEL[tier+1]+" at "+(1100+tier*200),16,WHITE,true);
            text(body,"Your rating starts at 1000. Only your first daily answer counts. Beating a harder puzzle earns more points. Retries and practice are free.",15,DIM,false);
            int solved=0,days=0;
            for(String key:prefs.getAll().keySet()){
                if(key.startsWith("p"))solved++;
                if(key.matches("d[0-9]+"))days++;
            }
            text(body,"\n"+solved+" / "+first(topics.length())+" practice puzzles solved",22,WHITE,true);
            text(body,days+" daily puzzles solved  ·  "+streak()+" day streak",16,GREEN,false);
            button("Practice another puzzle  →",true,()->open(1,-1));
            button("Pycore "+version()+"   ·   Check for updates ↗",false,()->{
                try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://github.com/xlrrr8/pycore/releases/latest")));}
                catch(ActivityNotFoundException e){Toast.makeText(this,"Visit github.com/xlrrr8/pycore/releases",1).show();}
            });
        }else if(index<0){
            library();
            for(int j=0;j<bank.length();j++){
                int k=j;
                button((prefs.contains("p"+k)?"✓   ":String.format(Locale.US,"%02d   ",k+1))+bank.optJSONArray(k).optString(0),false,()->open(1,k));
            }
        }else puzzle();
    }
    Drawable getDrawableIcon(){
        Drawable d=getDrawable(getResources().getIdentifier("icon","drawable",getPackageName()));
        d.setBounds(0,0,dp(34),dp(34));return d;
    }
    String version(){
        try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}
        catch(Exception e){return "";}
    }
    void puzzle(){
        JSONArray q=tab==0?daily:practice;
        boolean solved=tab==0?prefs.contains("d"+day):message.equals("Solved");
        int answer=q.optInt(4);
        String date=LocalDate.now().format(DateTimeFormatter.ofPattern("MMM d",Locale.ENGLISH));
        if(tab==0 && !legacy()){
            boolean rated=prefs.contains("delta"+day);
            text(body,"Rating "+rating()+"   ·   "+(rated?change():"Puzzle "+Rating.difficulty(before(),day)),16,PURPLE,true);
            if(!rated)text(body,"Only your first answer affects your rating.",13,DIM,false);
        }
        boolean inTopic=tab==1 && index>=bank.length();
        String level=inTopic?Rating.LEVEL[q.optInt(7)]:tab==0&&!legacy()?Rating.LEVEL[Rating.tier(before())]:(q.optInt(7)==1?"Medium":"Easy");
        text(body,(tab==0?date:inTopic?((index-bank.length())%PER_TOPIC+1)+" / 200":"Practice")+"    /    "+q.optString(1)+"    /    "+level,14,PURPLE,true);
        text(body,q.optString(0),22,WHITE,true);
        text(body,"What does this Python code print?",16,DIM,false);
        SpannableString code=new SpannableString(q.optString(2));
        Matcher m=Pattern.compile("'[^']*'|\\b(print|range|len|reverse|append|get|sum|zip|enumerate|next|iter|map|set|max|min)\\b|\\b(for|in|def|return|if|continue|break|else|True|lambda|try|finally|or)\\b|[0-9]+").matcher(code);
        while(m.find())code.setSpan(new ForegroundColorSpan(m.group(1)!=null?0xff80d5ff:m.group(2)!=null?PURPLE:m.group().startsWith("'")?GREEN:0xffffbb87),m.start(),m.end(),33);
        TextView c=text(body,code,15,WHITE,false);
        c.setTypeface(Typeface.MONOSPACE);c.setLineSpacing(dp(3),1);box(c,0xff161623,0xff313147);
        TextView tip=text(body,hint?"Hide hint   −   "+q.optString(5):"◇   Show hint",15,PURPLE,true);
        tip.setMinHeight(dp(46));tip.setGravity(Gravity.CENTER_VERTICAL);
        tip.setOnClickListener(v->{hint=!hint;render();});
        for(int j=0;j<4;j++){
            int k=j;
            TextView t=button("ABCD".charAt(k)+"     "+q.optJSONArray(3).optString(k),false,()->{
                choice=k;message="";render();bottom();
            });
            t.setTypeface(Typeface.MONOSPACE);
            if(solved){
                t.setEnabled(false);
                if(j==answer){box(t,0xff16352f,GREEN);t.setTextColor(GREEN);}
            }else if(j==choice)box(t,0xff372951,PURPLE);
        }
        if(solved){
            text(body,"✓  Solved"+(tab==0&&!legacy()?"    ·    "+change():""),18,GREEN,true);
            text(body,q.optString(6),16,WHITE,false);
            int next=tab==0?-1:nextPractice(index);
            button(next>=0?"Next practice puzzle   →":"Choose a topic   →",true,()->open(1,next));
        }else{
            if(tab==0 && prefs.contains("delta"+day))text(body,change()+"   ·   Free retries",15,PURPLE,true);
            if(!message.isEmpty())text(body,message,15,0xffffad94,false);
            button("Check answer   →",true,()->{
                if(day!=LocalDate.now().toEpochDay()){open(0,-1);return;}
                SharedPreferences.Editor edit=prefs.edit();
                if(tab==0 && choice>=0 && !prefs.contains("start"+day)){
                    int old=rating();
                    int next=Rating.update(old,Rating.difficulty(old,day),choice==answer);
                    edit.putBoolean("expanded"+day,true).putInt("start"+day,old).putInt("delta"+day,next-old)
                        .putInt("rating",next);
                }
                if(choice==answer){

                    if(tab==0)edit.putBoolean("d"+day,true); else edit.putBoolean("p"+index,true);
                    message="Solved";
                }else message=choice<0?"Choose an answer first.":"Try again. Follow the values line by line.";
                edit.apply();
                render();bottom();
            }).setGravity(Gravity.CENTER);
        }
    }
    void bottom(){scroll.post(()->scroll.smoothScrollTo(0,body.getHeight()));}

    class Landscape extends Drawable {
        public void draw(Canvas c){
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            RectF r=new RectF(getBounds());
            Path clip=new Path();clip.addRoundRect(r,dp(16),dp(16),Path.Direction.CW);
            c.save();c.clipPath(clip);c.scale(r.width()/360,r.height()/100);
            p.setShader(new LinearGradient(80,0,350,110,new int[]{0xff302453,0xff7150bb,0xffff9e91},null,Shader.TileMode.CLAMP));
            c.drawPaint(p);p.setShader(null);
            Random rand=new Random(6);p.setColor(0xffeedaff);
            for(int i=0;i<42;i++)c.drawCircle(rand.nextInt(360),rand.nextInt(55),rand.nextFloat(),p);
            p.setColor(0xffffd697);c.drawCircle(289,40,21,p);
            for(int i=0;i<3;i++){
                p.setColor(new int[]{0xff694898,0xff463379,0xff251d49}[i]);
                Path path=new Path();path.moveTo(0,100);
                for(int x=0;x<=360;x+=12)path.lineTo(x,67+i*14+rand.nextInt(11)-(float)Math.cos(x*.06+i*2)*Math.max(0,x-130)*.12f);
                path.lineTo(360,100);path.close();c.drawPath(path,p);
            }
            c.restore();
        }
        public void setAlpha(int a){}
        public void setColorFilter(ColorFilter f){}
        public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
}
