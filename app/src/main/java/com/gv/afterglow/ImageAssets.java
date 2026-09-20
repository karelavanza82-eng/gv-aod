package com.gv.afterglow;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.net.Uri;
import com.google.android.gms.common.moduleinstall.ModuleInstall;
import com.google.android.gms.common.moduleinstall.ModuleInstallClient;
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** Runs on the editor's worker thread. Gallery originals are never modified. */
public final class ImageAssets {
    private static SubjectSegmenter segmenter;
    private ImageAssets() {}
    private static synchronized SubjectSegmenter segmenter() {
        if(segmenter==null)segmenter=SubjectSegmentation.getClient(new SubjectSegmenterOptions.Builder().enableForegroundBitmap().build());
        return segmenter;
    }
    public static String importImage(Context c, Uri uri) throws IOException {
        Bitmap bitmap=ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.getContentResolver(),uri),(decoder,info,source)->{
            int w=info.getSize().getWidth(),h=info.getSize().getHeight();
            float scale=Math.min(1f,1024f/Math.max(w,h));
            decoder.setTargetSize(Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)));
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
        });
        try{return save(c,bitmap);}finally{bitmap.recycle();}
    }
    public static String save(Context c, Bitmap bitmap) throws IOException {
        String name="layer-"+UUID.randomUUID()+".png";
        try(FileOutputStream out=c.openFileOutput(name,Context.MODE_PRIVATE)) {
            if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("Could not save image");
        }
        return name;
    }
    public static boolean hasTransparency(Context c,String name) {
        Bitmap bitmap=BitmapFactory.decodeFile(new File(c.getFilesDir(),name).getPath());
        if(bitmap==null)return false;
        try {
            for(int y=0;y<bitmap.getHeight();y+=2)for(int x=0;x<bitmap.getWidth();x+=2)
                if(android.graphics.Color.alpha(bitmap.getPixel(x,y))<250)return true;
            return false;
        } finally { bitmap.recycle(); }
    }
    public static String removeBackground(Context c,String name) throws Exception {
        SubjectSegmenter client=segmenter();
        Bitmap input=null;
        try {
            ModuleInstallClient modules=ModuleInstall.getClient(c);
            if(!Tasks.await(modules.areModulesAvailable(client),15,TimeUnit.SECONDS).areModulesAvailable()) {
                Tasks.await(modules.installModules(ModuleInstallRequest.newBuilder().addApi(client).build()),15,TimeUnit.SECONDS);
                long deadline=android.os.SystemClock.elapsedRealtime()+45000;
                while(!Tasks.await(modules.areModulesAvailable(client),10,TimeUnit.SECONDS).areModulesAvailable()) {
                    if(android.os.SystemClock.elapsedRealtime()>deadline)throw new IOException("The background-removal model is still downloading. Connect to the internet and try again shortly.");
                    Thread.sleep(1000);
                }
            }
            input=BitmapFactory.decodeFile(new File(c.getFilesDir(),name).getPath());
            if(input==null)throw new IOException("Could not read this image. Import it again.");
            Bitmap cutout=Tasks.await(client.process(InputImage.fromBitmap(input,0)),45,TimeUnit.SECONDS).getForegroundBitmap();
            if(cutout==null)throw new IOException("No subject found. Try a photo with a clearly visible person, pet, or object.");
            try {
                boolean foreground=false,background=false;
                for(int y=0;y<cutout.getHeight();y+=4)for(int x=0;x<cutout.getWidth();x+=4){int alpha=android.graphics.Color.alpha(cutout.getPixel(x,y));foreground|=alpha>32;background|=alpha<224;}
                if(!foreground || !background)throw new IOException("Could not separate a subject from its background. Try a clearer photo.");
                return save(c,cutout);
            } finally { if(cutout!=input)cutout.recycle(); }
        } finally {
            // The Play-services beta can throw on its own executor while closing a graph that
            // rejected an image. Keep one process-scoped client so failures reach the UI instead
            // of terminating the app; Android reclaims the native graph with the app process.
            if(input!=null)input.recycle();
        }
    }
}
