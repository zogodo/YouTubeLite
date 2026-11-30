package me.zogodo.youtubelite;

import android.content.Context;
import android.util.Log;

import java.io.BufferedWriter;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;

public class CookieTool
{
    public static String RawFileToString(Context act, int file_id)
    {
        //读取Raw文件成字符串
        //注意:不能只 read() 一次——read 不保证填满缓冲区,文件大时还会被截断,
        //截断后的 JS 是语法错误,整段都不会执行,所以要循环读到 EOF
        InputStream is = act.getResources().openRawResource(file_id);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        try
        {
            int count;
            while ((count = is.read(buffer)) != -1)
            {
                baos.write(buffer, 0, count);
            }
        }
        catch (IOException e)
        {
            e.printStackTrace();
        }
        finally
        {
            try
            {
                is.close();
            }
            catch (IOException e)
            {
                e.printStackTrace();
            }
        }
        return new String(baos.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
    }

    public static void SaveCookie(Context ctt, String cookieStr, String domain)
    {
        String filePath = ctt.getFilesDir().getPath() + "/" + domain;
        Log.e("zzz Cookie w", filePath + " | " + cookieStr);
        if (cookieStr == null)
        {
            return;
        }
        BufferedWriter writer;
        try
        {
            writer = new BufferedWriter(new FileWriter(filePath));
            writer.write(cookieStr);
            writer.close();
        }
        catch (IOException e)
        {
            e.printStackTrace();
        }
    }

    public static String ReadCookie(Context ctt, String domain)
    {
        String filePath = ctt.getFilesDir().getPath() + "/" + domain;
        File file = new File(filePath);
        long fileLength = file.length();
        byte[] fileContent = new byte[(int)fileLength];
        try
        {
            FileInputStream in = new FileInputStream(file);
            in.read(fileContent);
            in.close();
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
        String cookieStr = new String(fileContent);
        Log.e("zzz Cookie r", filePath + " | " + cookieStr);
        return cookieStr;
    }
}
