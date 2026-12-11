package dev.chesscraft.client;

import dev.chesscraft.ChessCraft;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.PacketByteBuf;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import java.util.List;

public class ChessScreen extends Screen {
    private final LivingEntity opponent;
    private final ChessGame game = new ChessGame();
    private long whiteMs = 180000, blackMs = 180000, lastTick;
    private int boardX, boardY, cell;
    private boolean finished;
    private long aiReadyAt;
    private String opponentName;
    private final int elo;

    public ChessScreen(LivingEntity opponent) {
        super(Text.literal("ChessCraft"));
        this.opponent=opponent; this.opponentName=opponent.getDisplayName().getString();
        String id=net.minecraft.registry.Registries.ENTITY_TYPE.getId(opponent.getType()).toString();
        this.elo=id.contains("ender_dragon")?2200:id.contains("enderman")||id.contains("blaze")||id.contains("witch")?1000:
            id.contains("villager")?500:id.contains("chicken")?100:id.contains("cow")||id.contains("pig")||id.contains("sheep")?300:
            id.contains("zombie")||id.contains("skeleton")||id.contains("spider")?750:500;
        game.start(); lastTick=System.currentTimeMillis();
    }
    @Override public void tick() {
        super.tick();
        if(finished)return;
        long now=System.currentTimeMillis(), elapsed=Math.max(0,now-lastTick);lastTick=now;
        if(game.white)whiteMs-=elapsed;else blackMs-=elapsed;
        if(whiteMs<=0||blackMs<=0){finished=true; if(whiteMs<=0)close();else win();}
        if (!game.white && !game.over) {
            if (aiReadyAt == 0L) aiReadyAt = now + 3000L;
            if (now >= aiReadyAt) {
                ChessGame.Move ai = game.chooseAI(elo);
                if (ai != null) game.play(ai);
                aiReadyAt = 0L;
                if (game.over) finished = true;
            }
        } else {
            aiReadyAt = 0L;
        }
    }
    private void win(){
        if(finished)return; finished=true;
        MinecraftClient c= MinecraftClient.getInstance();
        if(c.player!=null&&opponent.isAlive()&&c.player.squaredDistanceTo(opponent)<=64) {
            PacketByteBuf buf=PacketByteBufs.create();buf.writeVarInt(opponent.getId());
            ClientPlayNetworking.send(ChessCraft.CLAIM_WIN,buf);
        }
        close();
    }
    @Override public boolean mouseClicked(double mx,double my,int button){
        if(button!=0||finished)return true;
        if(mx<boardX||my<boardY||mx>=boardX+cell*8||my>=boardY+cell*8)return true;
        int col=(int)(mx-boardX)/cell,row=(int)(my-boardY)/cell,sq=row*8+col;
        if(game.selected<0){if(game.b[sq]!=0&&ChessGame.isWhite(game.b[sq]))game.selected=sq;}
        else {
            ChessGame.Move found=null;
            for(var m:game.legal)if(m.from()==game.selected&&m.to()==sq){found=m;break;}
            if(found!=null){game.play(found);aiReadyAt=0L;if(game.over){finished=true;}}
            else if(game.b[sq]!=0&&ChessGame.isWhite(game.b[sq]))game.selected=sq;else game.selected=-1;
        }
        return true;
    }
    @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta){
        renderBackground(ctx);
        cell=Math.min(56,Math.min((width-30)/8,(height-100)/8));boardX=(width-cell*8)/2;boardY=(height-cell*8)/2+15;
        ctx.fill(width/2-126, boardY-48, width/2+126, boardY-8, 0xAA202020);
        ctx.drawBorder(width/2-126, boardY-48, 252, 40, 0xFFB99A65);
        ctx.fill(width/2-119, boardY-42, width/2-83, boardY-14, 0xFF594735);
        String mobMark = opponentName.isEmpty() ? "?" : opponentName.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(mobMark), width/2-101, boardY-36, 0xFFFFE6B0);
        ctx.drawTextWithShadow(textRenderer, Text.literal(opponentName+"  •  Elo "+elo), width/2-76, boardY-36, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer,Text.literal("Ты: "+clock(whiteMs)+"     "+clock(blackMs)+" : Противник"),width/2,boardY-23,0xFFFFD66B);
        for(int r=0;r<8;r++)for(int c=0;c<8;c++){
            int sq=r*8+c,x=boardX+c*cell,y=boardY+r*cell;
            boolean light = ((r + c) & 1) == 0;
            ctx.fill(x, y, x + cell, y + cell, light ? 0xFFD6B887 : 0xFF76513A);
            // Plank-like grain gives the board a Minecraft wood-block appearance.
            for (int line = 1; line < 4; line++) {
                int yy = y + line * cell / 4;
                ctx.fill(x + 2, yy, x + cell - 2, yy + 1, light ? 0x33724B2B : 0x33502D1B);
            }
            if (game.selected == sq) ctx.fill(x, y, x + cell, y + cell, 0x668FE8FF);
            if (game.b[sq] != 0 && Character.toLowerCase(game.b[sq]) == 'k' && game.white == ChessGame.isWhite(game.b[sq])) {
                // Mark the side-to-move king when it is currently in check.
                if (game.isKingInCheck()) ctx.fill(x, y, x + cell, y + cell, 0x99FF2020);
            }
            ctx.drawBorder(x, y, cell, cell, 0x88000000);
            char p=game.b[sq];
            if(p!=0) {
                String symbol = glyph(p);
                int pieceColor = ChessGame.isWhite(p) ? 0xFFFFF4D6 : 0xFF211A16;
                ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(symbol), x + cell/2, y + (cell - 9)/2, pieceColor);
            }
        }
        ctx.drawCenteredTextWithShadow(textRenderer,Text.literal(game.white?"Твой ход":"Ход противника"),width/2,boardY+cell*8+8,0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer,Text.literal("Выбери фигуру, затем клетку. ESC — выйти."),width/2,boardY+cell*8+21,0xFFCCCCCC);
        super.render(ctx,mouseX,mouseY,delta);
    }
    private String clock(long ms){ms=Math.max(0,ms);return String.format("%d:%02d",(ms/60000),(ms/1000)%60);}
    private String glyph(char p){return switch(p){case 'K','k'->"♚";case 'Q','q'->"♛";case 'R','r'->"♜";case 'B','b'->"♝";case 'N','n'->"♞";default->"♟";};}
    @Override public boolean shouldPause(){return false;}
}
