package studio.minereal.vyro;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class StatisticsScreen extends Screen {
    private final Screen parent;
    public StatisticsScreen(Screen parent) { super(Text.literal("VYRO — Статистика")); this.parent=parent; }

    @Override public void render(DrawContext context,int mouseX,int mouseY,float delta) {
        context.fill(0,0,width,height,0xD9000000);
        int w=Math.min(width-16,360), h=Math.min(height-16,300), x=(width-w)/2, y=(height-h)/2;
        context.fill(x-2,y-2,x+w+2,y+h+2,0x663B2B61);
        context.fill(x,y,x+w,y+h,0xF00B0B12);
        context.fill(x,y,x+w,y+2,0xFFF97316);
        context.drawTextWithShadow(textRenderer,Text.literal("VYRO / СТАТИСТИКА"),x+12,y+12,0xFFB7A1FF);
        context.drawTextWithShadow(textRenderer,Text.literal("Текущий сервер или мир · ESC — назад"),x+12,y+25,0xFF9CA3AF);
        int rowY=y+45;
        for(String line:StatisticsService.displayLines(MinecraftClient.getInstance())) {
            if(rowY+10>y+h-12) break;
            context.drawTextWithShadow(textRenderer,Text.literal(line),x+12,rowY,0xFFF5F5F5);
            rowY+=14;
        }
        super.render(context,mouseX,mouseY,delta);
    }
    @Override public boolean keyPressed(KeyInput input) {
        if(input.key()==GLFW.GLFW_KEY_ESCAPE){MinecraftClient.getInstance().setScreen(parent);return true;}
        return super.keyPressed(input);
    }
    @Override public boolean shouldPause(){return false;}
}
