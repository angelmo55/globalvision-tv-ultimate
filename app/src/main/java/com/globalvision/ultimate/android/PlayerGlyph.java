package com.globalvision.ultimate.android;
import android.graphics.*;import android.graphics.drawable.Drawable;
/** Vector controls avoid missing TV font glyphs and clipped labels. */
final class PlayerGlyph extends Drawable {
 final String kind;final Paint p=new Paint(3);
 PlayerGlyph(String kind){this.kind=kind;}
 @Override public void draw(Canvas canvas){canvas.save();Rect b=getBounds();canvas.translate(b.left,b.top);canvas.scale(b.width()/32f,b.height()/32f);p.setColor(Color.WHITE);p.setStrokeWidth(2);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);Path path=new Path();
 switch(kind){
 case "play":p.setStyle(Paint.Style.FILL);path.moveTo(10,5);path.lineTo(27,16);path.lineTo(10,27);path.close();canvas.drawPath(path,p);break;
 case "pause":p.setStyle(Paint.Style.FILL);canvas.drawRect(8,5,13,27,p);canvas.drawRect(19,5,24,27,p);break;
 case "previous":case "next":p.setStyle(Paint.Style.FILL);boolean prev=kind.equals("previous");if(prev){canvas.drawRect(4,7,7,25,p);path.moveTo(25,7);path.lineTo(10,16);path.lineTo(25,25);}else{canvas.drawRect(25,7,28,25,p);path.moveTo(7,7);path.lineTo(22,16);path.lineTo(7,25);}path.close();canvas.drawPath(path,p);break;
 case "rewind":case "forward":canvas.drawArc(new RectF(5,3,27,25),kind.equals("rewind")?190:-10,280,false,p);boolean rev=kind.equals("rewind");canvas.drawLine(rev?5:27,4,rev?5:27,12,p);canvas.drawLine(rev?5:27,12,rev?12:20,10,p);p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));p.setTextSize(13);canvas.drawText("10",16,24,p);break;
 case "audio":path.moveTo(3,12);path.lineTo(9,12);path.lineTo(16,6);path.lineTo(16,26);path.lineTo(9,20);path.lineTo(3,20);path.close();canvas.drawPath(path,p);canvas.drawArc(new RectF(13,8,25,24),-65,130,false,p);canvas.drawArc(new RectF(15,3,31,29),-60,120,false,p);break;
 case "subtitles":canvas.drawRoundRect(new RectF(2,6,30,26),3,3,p);p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(14);p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));canvas.drawText("CC",16,21,p);break;
 case "fullscreen":for(int x:new int[]{4,28})for(int y:new int[]{4,28}){canvas.drawLine(x,y,x+(x==4?7:-7),y,p);canvas.drawLine(x,y,x,y+(y==4?7:-7),p);}break;
 case "format":canvas.drawRect(3,6,29,26,p);canvas.drawRect(8,10,24,22,p);break;
 case "cast":canvas.drawLine(3,5,29,5,p);canvas.drawLine(29,5,29,25,p);canvas.drawLine(29,25,17,25,p);canvas.drawLine(3,5,3,11,p);canvas.drawArc(new RectF(-10,12,16,38),-90,90,false,p);canvas.drawArc(new RectF(-5,17,11,33),-90,90,false,p);p.setStyle(Paint.Style.FILL);canvas.drawCircle(3,25,2,p);break;
 case "close":canvas.drawLine(8,8,24,24,p);canvas.drawLine(8,24,24,8,p);break;
 }
 canvas.restore();}
 @Override public void setAlpha(int a){p.setAlpha(a);}@Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}@Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
