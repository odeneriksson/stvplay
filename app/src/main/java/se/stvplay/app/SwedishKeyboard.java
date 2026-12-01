package se.stvplay.app;

import android.app.AlertDialog;
import android.text.Editable;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import java.util.function.Consumer;

/** A local, Swedish, D-pad-friendly keyboard, independent of the installed IME. */
final class SwedishKeyboard {
    private final MainActivity host;
    private EditText field;
    private AlertDialog dialog;
    private boolean upperCase=false;
    private final java.util.List<Button> letterButtons=new java.util.ArrayList<>();
    SwedishKeyboard(MainActivity host) { this.host=host; }

    void show(String title, String initial, String actionLabel, Consumer<String> action) {
        show(title,initial,actionLabel,action,false);
    }

    void show(String title, String initial, String actionLabel, Consumer<String> action, boolean multiline) {
        show(title,initial,actionLabel,action,multiline,false);
    }

    void show(String title, String initial, String actionLabel, Consumer<String> action, boolean multiline, boolean voiceEnabled) {
        LinearLayout content=new LinearLayout(host);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(host.dp(12),host.dp(4),host.dp(12),host.dp(8));
        field=new EditText(host);
        field.setSingleLine(!multiline);
        field.setTextSize(20);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS | (multiline?InputType.TYPE_TEXT_FLAG_MULTI_LINE:0));
        if(multiline){field.setGravity(Gravity.TOP | Gravity.START);field.setVerticalScrollBarEnabled(true);field.setHorizontallyScrolling(false);}
        field.setShowSoftInputOnFocus(false);
        field.setImeOptions(multiline?EditorInfo.IME_FLAG_NO_ENTER_ACTION:EditorInfo.IME_ACTION_DONE);
        field.setHint("Skriv här");
        field.setContentDescription("Textfält");
        field.setText(initial);
        field.setSelection(field.length());
        content.addView(field,new LinearLayout.LayoutParams(-1,host.dp(multiline?92:48)));

        Button voice=null;
        if(voiceEnabled){
            LinearLayout voiceRow=row(content);
            voice=key(voiceRow,"🎙 Sök med rösten",1,()->{
                host.voiceSearch.start(value->{
                    if(dialog!=null&&dialog.isShowing()){
                        dialog.dismiss();
                        action.accept(value);
                    }
                });
            });
            voice.setContentDescription("Sök med rösten på svenska");
        }
        String[][] keys={
            {"1","2","3","4","5","6","7","8","9","0"},
            {"Q","W","E","R","T","Y","U","I","O","P","Å"},
            {"A","S","D","F","G","H","J","K","L","Ö","Ä"},
            {"Z","X","C","V","B","N","M","-",",",".","'"}
        };
        Button firstLetter=null;
        for(int i=0;i<keys.length;i++){
            LinearLayout row=row(content);
            for(String key:keys[i]){
                Button b=key(row,key,1,()->insert(upperCase?key:key.toLowerCase(java.util.Locale.forLanguageTag("sv-SE"))));
                if(multiline&&Character.isLetter(key.charAt(0))){letterButtons.add(b);b.setText(key.toLowerCase(java.util.Locale.forLanguageTag("sv-SE")));}
                if(i==1&&firstLetter==null)firstLetter=b;
            }
        }
        if(multiline){
            LinearLayout symbols=row(content);
            key(symbols,"Aa",2,this::toggleCase).setContentDescription("Växla mellan stora och små bokstäver");
            for(String symbol:new String[]{"!","?",":",";","/","@","(",")","&","©"})key(symbols,symbol,1,()->insert(symbol));
        }
        LinearLayout edits=row(content);
        key(edits,"Mellanslag",2,()->insert(" "));
        if(multiline)key(edits,"Ny rad",2,()->insert("\n"));
        key(edits,"←",1,()->moveCursor(-1)).setContentDescription("Flytta markören åt vänster");
        key(edits,"→",1,()->moveCursor(1)).setContentDescription("Flytta markören åt höger");
        key(edits,"Radera",2,this::erase);
        key(edits,"Rensa",2,()->field.setText(""));
        Runnable submit=()->{String value=field.getText().toString();if(!multiline)value=value.trim();dialog.dismiss();action.accept(value);};
        LinearLayout actions=row(content);
        key(actions,"Avbryt",1,()->dialog.dismiss());
        Button done=key(actions,actionLabel,2,submit);
        if(!multiline)field.setOnEditorActionListener((v,id,event)->{
            if(id==EditorInfo.IME_ACTION_DONE||(event!=null&&event.getKeyCode()==KeyEvent.KEYCODE_ENTER&&event.getAction()==KeyEvent.ACTION_UP)){submit.run();return true;}
            return false;
        });
        ScrollView scroll=new ScrollView(host);
        scroll.setFillViewport(true);
        scroll.setFocusable(false);
        scroll.addView(content);
        dialog=new AlertDialog.Builder(host).setTitle(title).setView(scroll).create();
        final Button initialFocus=voiceEnabled?voice:firstLetter;
        if(voiceEnabled)dialog.setOnDismissListener(d->host.voiceSearch.cancel());
        dialog.setOnShowListener(d->{
            if(dialog.getWindow()!=null){
                dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
                int width=Math.min(host.dp(840),(int)(host.getResources().getDisplayMetrics().widthPixels*0.94));
                dialog.getWindow().setLayout(width,WindowManager.LayoutParams.WRAP_CONTENT);
            }
            // Start on a letter for a new search, or on Search for a repeated search.
            if((voiceEnabled||initial.isEmpty())&&initialFocus!=null)initialFocus.requestFocus();else done.requestFocus();
        });
        dialog.show();
    }
    private void toggleCase(){
        upperCase=!upperCase;
        java.util.Locale locale=java.util.Locale.forLanguageTag("sv-SE");
        for(Button b:letterButtons){String label=b.getText().toString();b.setText(upperCase?label.toUpperCase(locale):label.toLowerCase(locale));}
    }
    private LinearLayout row(LinearLayout parent){
        LinearLayout row=new LinearLayout(host);row.setGravity(Gravity.CENTER_VERTICAL);
        parent.addView(row,new LinearLayout.LayoutParams(-1,-2));return row;
    }
    private Button key(LinearLayout row,String label,float weight,Runnable action){
        Button b=host.button(label,action);b.setTextSize(15);b.setGravity(Gravity.CENTER);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);
        b.setPadding(host.dp(1),0,host.dp(1),0);b.setSingleLine(true);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,host.dp(40),weight);
        lp.setMargins(host.dp(2),host.dp(2),host.dp(2),host.dp(2));row.addView(b,lp);return b;
    }
    private int start(){return Math.max(0,field.getSelectionStart());}
    private int end(){return Math.max(0,field.getSelectionEnd());}
    private void insert(String value){
        int a=Math.min(start(),end()), b=Math.max(start(),end());
        field.getText().replace(a,b,value);field.setSelection(a+value.length());
    }
    private void erase(){
        int a=Math.min(start(),end()), b=Math.max(start(),end());Editable e=field.getText();
        if(a!=b){e.delete(a,b);field.setSelection(a);}
        else if(a>0){int from=Character.offsetByCodePoints(e,a,-1);e.delete(from,a);field.setSelection(from);}
    }
    private void moveCursor(int direction){
        int position=end();int length=field.length();
        if(direction<0&&position>0||direction>0&&position<length){position=Character.offsetByCodePoints(field.getText(),position,direction);}
        field.setSelection(position);
    }
}
