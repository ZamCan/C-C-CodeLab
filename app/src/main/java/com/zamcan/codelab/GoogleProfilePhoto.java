package com.zamcan.codelab;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import org.json.JSONObject;
import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import javax.net.ssl.HttpsURLConnection;

/** Optional authentic Google avatar. No token or profile URL is persisted or logged. */
final class GoogleProfilePhoto {
    private static final String USERINFO="https://openidconnect.googleapis.com/v1/userinfo";
    static final class Result {
        final Bitmap bitmap; final boolean expired;
        Result(Bitmap bitmap,boolean expired){this.bitmap=bitmap;this.expired=expired;}
    }
    static boolean isGooglePhotoUrl(URL url){
        if(!"https".equalsIgnoreCase(url.getProtocol())||url.getUserInfo()!=null
                ||(url.getPort()!=-1&&url.getPort()!=443))return false;
        String host=url.getHost().toLowerCase(Locale.ROOT);
        return host.equals("googleusercontent.com")||host.endsWith(".googleusercontent.com");
    }
    static Result fetch(String token,String uid){
        if(token==null||token.trim().isEmpty()||uid==null||uid.isEmpty())return new Result(null,false);
        HttpsURLConnection c=null;
        try{
            c=open(new URL(USERINFO));c.setRequestProperty("Authorization","Bearer "+token);
            c.setRequestProperty("Accept","application/json");
            int status=c.getResponseCode();
            if(status==401)return new Result(null,true);
            if(status!=200)return new Result(null,false);
            JSONObject user=new JSONObject(new String(read(c,64*1024),StandardCharsets.UTF_8));
            if(!uid.equals(user.optString("sub")))return new Result(null,false);
            URL photo=new URL(user.optString("picture",""));
            return new Result(isGooglePhotoUrl(photo)?download(photo):null,false);
        }catch(Exception ignored){return new Result(null,false);}
        finally{if(c!=null)c.disconnect();}
    }
    private static Bitmap download(URL url)throws IOException{
        HttpsURLConnection c=open(url);
        try{
            c.setRequestProperty("Accept","image/*");
            if(c.getResponseCode()!=200)return null;
            String type=c.getContentType();
            if(type==null||!type.toLowerCase(Locale.ROOT).startsWith("image/"))return null;
            byte[] bytes=read(c,2*1024*1024);
            BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
            BitmapFactory.decodeByteArray(bytes,0,bytes.length,bounds);
            if(bounds.outWidth<=0||bounds.outHeight<=0||bounds.outWidth>8192||bounds.outHeight>8192)return null;
            BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=1;
            while(Math.max(bounds.outWidth,bounds.outHeight)/opts.inSampleSize>256)opts.inSampleSize*=2;
            return BitmapFactory.decodeByteArray(bytes,0,bytes.length,opts);
        }finally{c.disconnect();}
    }
    private static HttpsURLConnection open(URL url)throws IOException{
        HttpsURLConnection c=(HttpsURLConnection)url.openConnection();
        c.setInstanceFollowRedirects(false);c.setConnectTimeout(7000);c.setReadTimeout(7000);c.setUseCaches(false);
        return c;
    }
    private static byte[] read(HttpsURLConnection c,int limit)throws IOException{
        if(c.getContentLength()>limit)throw new IOException("Response too large");
        try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buffer=new byte[4096];int n;
            while((n=in.read(buffer))!=-1){if(out.size()+n>limit)throw new IOException("Response too large");out.write(buffer,0,n);}
            return out.toByteArray();
        }
    }
}
