package com.pnljournal.app;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.widget.Toast;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private static final int PICK_CSV=10, SAVE_FILE=11;
    private WebView web;
    private ValueCallback<Uri[]> fileCallback;
    private String pendingContent, pendingMime, pendingName;
    private StoreDb db;

    @Override public void onCreate(Bundle state) { super.onCreate(state);
        getWindow().setStatusBarColor(android.graphics.Color.rgb(14,19,32));
        getWindow().setNavigationBarColor(android.graphics.Color.rgb(14,19,32));
        db=new StoreDb(); web=new WebView(this); setContentView(web);
        WebSettings settings=web.getSettings(); settings.setJavaScriptEnabled(true); settings.setDomStorageEnabled(false);
        settings.setAllowFileAccess(false); settings.setAllowContentAccess(true); settings.setSupportZoom(false); settings.setBlockNetworkLoads(true);
        web.addJavascriptInterface(new Bridge(), "Android"); web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams params){
                if(fileCallback!=null) fileCallback.onReceiveValue(null); fileCallback=cb;
                Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("*/*");
                i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"text/csv","text/comma-separated-values","application/vnd.ms-excel","text/plain","application/json","*/*"});
                startActivityForResult(i,PICK_CSV); return true;
            }
        });
        web.loadUrl("file:///android_asset/index.html"); receive(getIntent());
    }
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);receive(intent);}
    private void receive(Intent intent){ if(intent==null)return; Uri uri=intent.getData();
        if(Intent.ACTION_SEND.equals(intent.getAction())) { Object x=intent.getParcelableExtra(Intent.EXTRA_STREAM); if(x instanceof Uri)uri=(Uri)x; }
        if(uri!=null){ final Uri chosen=uri; web.postDelayed(()->{try{String csv=read(chosen);web.evaluateJavascript("importCSV("+JSONObject.quote(csv)+")",null);}catch(Exception e){Toast.makeText(this,"Could not read CSV",Toast.LENGTH_LONG).show();}},900); }
    }
    private String read(Uri uri)throws Exception{StringBuilder s=new StringBuilder();try(InputStream in=getContentResolver().openInputStream(uri);BufferedReader r=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))){String line;while((line=r.readLine())!=null)s.append(line).append('\n');}return s.toString();}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);
        if(request==PICK_CSV){ if(fileCallback!=null){fileCallback.onReceiveValue(result==RESULT_OK&&data!=null?new Uri[]{data.getData()}:null);fileCallback=null;} }
        else if(request==SAVE_FILE&&result==RESULT_OK&&data!=null){try(OutputStream out=getContentResolver().openOutputStream(data.getData())){out.write((pendingContent==null?"":pendingContent).getBytes(StandardCharsets.UTF_8));Toast.makeText(this,"File saved",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(this,"Could not save file",Toast.LENGTH_LONG).show();}}
    }
    private class Bridge {
        @JavascriptInterface public String loadData(){return db.get();}
        @JavascriptInterface public void saveData(String value){db.put(value);}
        @JavascriptInterface public void exportBackup(String json){exportFile(json,"application/json","pnl-journal-backup.json");}
        @JavascriptInterface public void exportFile(String content,String mime,String filename){runOnUiThread(()->{pendingContent=content;pendingMime=mime;pendingName=filename;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(mime);i.putExtra(Intent.EXTRA_TITLE,filename);startActivityForResult(i,SAVE_FILE);});}
    }
    private class StoreDb extends SQLiteOpenHelper {
        StoreDb(){super(MainActivity.this,"pnl-journal.db",null,1);}
        public void onCreate(SQLiteDatabase d){d.execSQL("CREATE TABLE data (id INTEGER PRIMARY KEY CHECK(id=1), value TEXT NOT NULL)");}
        public void onUpgrade(SQLiteDatabase d,int old,int next){}
        synchronized String get(){try(Cursor c=getReadableDatabase().rawQuery("SELECT value FROM data WHERE id=1",null)){return c.moveToFirst()?c.getString(0):"{}";}}
        synchronized void put(String v){android.content.ContentValues cv=new android.content.ContentValues();cv.put("id",1);cv.put("value",v);getWritableDatabase().insertWithOnConflict("data",null,cv,SQLiteDatabase.CONFLICT_REPLACE);}
    }
    @Override public void onBackPressed(){if(web!=null&&web.canGoBack())web.goBack();else super.onBackPressed();}
}



