package se.stvplay.app;

import android.app.AlertDialog;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.function.Consumer;

/** Move a single saved row using the TV remote; commit only on explicit save. */
final class SavedMoveDialog {
    private final MainActivity host;
    private final List<Program> order;
    private final Consumer<List<Program>> onSave;
    private int index;
    private ListView rows;
    private ArrayAdapter<String> adapter;
    private TextView hint;
    private AlertDialog dialog;
    SavedMoveDialog(MainActivity host,List<Program> order,String id,Consumer<List<Program>> onSave){
        this.host=host;this.order=new ArrayList<>(order);this.onSave=onSave;index=SavedOrder.indexOf(this.order,id);
    }
    void show(){
        if(index<0)return;
        LinearLayout content=new LinearLayout(host);content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(host.dp(18),host.dp(8),host.dp(18),host.dp(8));
        hint=host.text("",16,host.ACCENT);content.addView(hint);
        rows=new ListView(host);rows.setFocusable(true);rows.setItemsCanFocus(false);
        rows.setSelector(host.bg(android.graphics.Color.TRANSPARENT,host.ACCENT));rows.setDrawSelectorOnTop(true);
        adapter=new ArrayAdapter<>(host,android.R.layout.simple_list_item_1,new ArrayList<>());
        rows.setAdapter(adapter);
        int height=Math.max(100,Math.min(280,host.getResources().getConfiguration().screenHeightDp/3));
        content.addView(rows,new LinearLayout.LayoutParams(-1,host.dp(height)));
        LinearLayout buttons=new LinearLayout(host);buttons.setGravity(Gravity.CENTER);
        buttons.addView(host.button("↑ Flytta upp",()->move(-1)));
        buttons.addView(host.button("↓ Flytta ned",()->move(1)));content.addView(buttons);
        rows.setOnKeyListener((v,key,event)->{
            if(key==KeyEvent.KEYCODE_DPAD_UP||key==KeyEvent.KEYCODE_DPAD_DOWN){
                if(event.getAction()==KeyEvent.ACTION_DOWN)move(key==KeyEvent.KEYCODE_DPAD_UP?-1:1);
                return true;
            }
            if(key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER||key==KeyEvent.KEYCODE_NUMPAD_ENTER){
                if(event.getAction()==KeyEvent.ACTION_UP&&!event.isCanceled())save();
                return true;
            }
            return false;
        });
        // The row is fixed for this move operation, even if another row is tapped.
        rows.setOnItemClickListener((parent,view,position,id)->rows.setSelection(index));
        dialog=new AlertDialog.Builder(host).setTitle("Flytta rad").setView(content)
            .setPositiveButton("Spara",(d,n)->onSave.accept(new ArrayList<>(order)))
            .setNegativeButton("Avbryt",null).create();
        dialog.show();refresh();rows.requestFocus();rows.post(()->{if(dialog.isShowing()){rows.requestFocus();rows.setSelection(index);}});
    }
    private void move(int delta){int next=SavedOrder.move(order,index,delta);if(next!=index){index=next;refresh();}}
    private void refresh(){
        hint.setText("↑ / ↓ flyttar raden · OK sparar · Bakåt avbryter\nPlats "+(index+1)+" av "+order.size());
        adapter.setNotifyOnChange(false);adapter.clear();
        for(int i=0;i<order.size();i++)adapter.add((i==index?"↕  ":"     ")+(i+1)+". "+order.get(i).title);
        adapter.notifyDataSetChanged();rows.setSelection(index);
    }
    private void save(){if(dialog!=null&&dialog.isShowing()){dialog.dismiss();onSave.accept(new ArrayList<>(order));}}
}
