package dev.chesscraft.client;

import java.util.*;

final class ChessGame {
    record Move(int from, int to, char promotion) {}
    final char[] b = new char[64];
    boolean white = true;
    int selected = -1;
    List<Move> legal = new ArrayList<>();
    boolean over = false;
    String result = "";
    private int ep = -1;
    private boolean wk = true, wq = true, bk = true, bq = true;

    ChessGame() {
        String back = "rnbqkbnr";
        for (int x=0;x<8;x++) { b[x]=back.charAt(x); b[8+x]='p'; b[48+x]='P'; b[56+x]=Character.toUpperCase(back.charAt(x)); }
    }
    static boolean isWhite(char p) { return p >= 'A' && p <= 'Z'; }
    static boolean isBlack(char p) { return p >= 'a' && p <= 'z'; }
    static int val(char p) { return switch(Character.toLowerCase(p)){case 'p'->100;case 'n'->320;case 'b'->330;case 'r'->500;case 'q'->900;case 'k'->20000;default->0;}; }
    List<Move> moves() {
        List<Move> out = new ArrayList<>();
        for(int i=0;i<64;i++) if(b[i]!=0 && isWhite(b[i])==white) pseudo(i,out);
        out.removeIf(m -> {
            char[] old=b.clone(); int oldEp=ep;
            boolean owk=wk,owq=wq,obk=bk,obq=bq;
            applyRaw(m); boolean check=inCheck(white);
            System.arraycopy(old,0,b,0,64); ep=oldEp;
            wk=owk;wq=owq;bk=obk;bq=obq;
            return check;
        });
        return out;
    }
    private void add(List<Move> out,int from,int to) {
        if(to<0||to>=64) return;
        if(Math.abs(from%8-to%8)>2) return;
        char t=b[to];
        if(t!=0 && isWhite(t)==white) return;
        if(Character.toLowerCase(b[from])=='p' && (to/8==0||to/8==7)) out.add(new Move(from,to,white?'Q':'q'));
        else out.add(new Move(from,to,(char)0));
    }
    private void pseudo(int i,List<Move> o) {
        char p=b[i]; int r=i/8,c=i%8; char kind=Character.toLowerCase(p); int dir=white?-1:1;
        if(kind=='p') {
            int nr=r+dir;
            if(nr>=0&&nr<8&&b[nr*8+c]==0) {
                add(o,i,nr*8+c);
                if((white&&r==6)||(!white&&r==1)) if(b[(r+2*dir)*8+c]==0) add(o,i,(r+2*dir)*8+c);
            }
            for(int dc:new int[]{-1,1}) { int nc=c+dc; if(nr>=0&&nr<8&&nc>=0&&nc<8) {
                int to=nr*8+nc; if(b[to]!=0&&isWhite(b[to])!=white) add(o,i,to);
                if(to==ep) o.add(new Move(i,to,(char)0));
            }}
        } else if(kind=='n') {
            int[][] d={{-2,-1},{-2,1},{-1,-2},{-1,2},{1,-2},{1,2},{2,-1},{2,1}};
            for(int[] a:d) if(r+a[0]>=0&&r+a[0]<8&&c+a[1]>=0&&c+a[1]<8) add(o,i,(r+a[0])*8+c+a[1]);
        } else if(kind=='k') {
            for(int dr=-1;dr<=1;dr++) for(int dc=-1;dc<=1;dc++) if((dr!=0||dc!=0)&&r+dr>=0&&r+dr<8&&c+dc>=0&&c+dc<8) add(o,i,(r+dr)*8+c+dc);
            if(white&&i==60&&!inCheck(true)) {
                if(wk&&b[61]==0&&b[62]==0&&!attacked(61,false)&&!attacked(62,false)) o.add(new Move(60,62,(char)0));
                if(wq&&b[59]==0&&b[58]==0&&b[57]==0&&!attacked(59,false)&&!attacked(58,false)) o.add(new Move(60,58,(char)0));
            }
            if(!white&&i==4&&!inCheck(false)) {
                if(bk&&b[5]==0&&b[6]==0&&!attacked(5,true)&&!attacked(6,true)) o.add(new Move(4,6,(char)0));
                if(bq&&b[3]==0&&b[2]==0&&b[1]==0&&!attacked(3,true)&&!attacked(2,true)) o.add(new Move(4,2,(char)0));
            }
        } else {
            int[][] dirs = kind=='b'?new int[][]{{-1,-1},{-1,1},{1,-1},{1,1}}:
                kind=='r'?new int[][]{{-1,0},{1,0},{0,-1},{0,1}}:
                new int[][]{{-1,-1},{-1,1},{1,-1},{1,1},{-1,0},{1,0},{0,-1},{0,1}};
            for(int[] d:dirs) { int rr=r+d[0],cc=c+d[1]; while(rr>=0&&rr<8&&cc>=0&&cc<8) { int to=rr*8+cc; if(b[to]==0)o.add(new Move(i,to,(char)0)); else {if(isWhite(b[to])!=white)o.add(new Move(i,to,(char)0));break;} rr+=d[0];cc+=d[1]; } }
        }
    }
    private boolean attacked(int sq,boolean byWhite) {
        for(int i=0;i<64;i++) if(b[i]!=0&&isWhite(b[i])==byWhite) {
            char k=Character.toLowerCase(b[i]); int r=i/8,c=i%8,tr=sq/8,tc=sq%8,dr=tr-r,dc=tc-c;
            if(k=='p'&&Math.abs(dc)==1&&dr==(byWhite?-1:1)) return true;
            if(k=='n'&&Math.abs(dr)*Math.abs(dc)==2) return true;
            if(k=='k'&&Math.max(Math.abs(dr),Math.abs(dc))==1) return true;
            boolean line=(k=='b'&&Math.abs(dr)==Math.abs(dc))||(k=='r'&&(dr==0||dc==0))||(k=='q'&&(dr==0||dc==0||Math.abs(dr)==Math.abs(dc)));
            if(line) {int sr=Integer.signum(dr),sc=Integer.signum(dc),rr=r+sr,cc=c+sc;boolean clear=true;while(rr!=tr||cc!=tc){if(b[rr*8+cc]!=0){clear=false;break;}rr+=sr;cc+=sc;}if(clear)return true;}
        } return false;
    }
    private boolean inCheck(boolean sideWhite) {
        int king=-1; for(int i=0;i<64;i++) if(b[i]==(sideWhite?'K':'k')) {king=i;break;}
        return king<0 || attacked(king,!sideWhite);
    }
    void play(Move m) { applyRaw(m); white=!white; legal=moves(); if(legal.isEmpty()){over=true;result=inCheck(white)?"Checkmate":"Draw by stalemate";} }
    private void applyRaw(Move m) {
        char p=b[m.from]; int from=m.from,to=m.to;
        if(Character.toLowerCase(p)=='p'&&to==ep&&b[to]==0) b[to+(white?8:-8)]=0;
        if(Character.toLowerCase(p)=='k'&&Math.abs(to-from)==2) {
            if(to>from){b[to-1]=b[to+1];b[to+1]=0;} else {b[to+1]=b[to-2];b[to-2]=0;}
        }
        if(p=='K'){wk=false;wq=false;} if(p=='k'){bk=false;bq=false;}
        if(from==63||to==63)wk=false;if(from==56||to==56)wq=false;if(from==7||to==7)bk=false;if(from==0||to==0)bq=false;
        ep=-1;if(Character.toLowerCase(p)=='p'&&Math.abs(to-from)==16)ep=(to+from)/2;
        b[to]=m.promotion!=0?m.promotion:p;b[from]=0;
    }
    Move chooseAI() { return chooseAI(eloFallback()); }

    private int eloFallback() { return 900; }

    Move chooseAI(int elo) {
        List<Move> ms = moves();
        if (ms.isEmpty()) return null;
        // Low-rated creatures make deliberately imperfect, varied choices.
        if (elo < 600) {
            List<Move> candidates = new ArrayList<>(ms);
            candidates.sort((a, z) -> Integer.compare(moveHeuristic(z), moveHeuristic(a)));
            int pool = Math.max(1, Math.min(candidates.size(), elo < 250 ? 8 : 4));
            return candidates.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(pool));
        }
        int depth = elo >= 1800 ? 3 : elo >= 950 ? 2 : 1;
        Move best = ms.get(0);
        int bestScore = Integer.MIN_VALUE;
        for (Move m : ms) {
            Snapshot snap = snapshot();
            applyRaw(m);
            white = !white;
            int score = -search(depth - 1, -1_000_000, 1_000_000);
            restore(snap);
            score += java.util.concurrent.ThreadLocalRandom.current().nextInt(elo >= 1800 ? 3 : 25);
            if (score > bestScore) { bestScore = score; best = m; }
        }
        return best;
    }

    private int search(int depth, int alpha, int beta) {
        List<Move> ms = moves();
        if (ms.isEmpty()) return inCheck(white) ? -100000 - depth : 0;
        if (depth <= 0) return evaluatePosition();
        ms.sort((a, z) -> Integer.compare(moveHeuristic(z), moveHeuristic(a)));
        int best = -1_000_000;
        for (Move m : ms) {
            Snapshot snap = snapshot();
            applyRaw(m);
            white = !white;
            int score = -search(depth - 1, -beta, -alpha);
            restore(snap);
            best = Math.max(best, score);
            alpha = Math.max(alpha, score);
            if (alpha >= beta) break;
        }
        return best;
    }

    private int moveHeuristic(Move m) {
        int score = b[m.to()] == 0 ? 0 : val(b[m.to()]) * 10 - val(b[m.from()]);
        if (m.promotion() != 0) score += 8000;
        return score;
    }

    private int evaluatePosition() {
        int score = 0;
        for (int i = 0; i < 64; i++) if (b[i] != 0) {
            char p = b[i]; int sign = isWhite(p) ? 1 : -1;
            int row = i / 8, col = i % 8;
            int center = 7 - (Math.abs(3 - row) + Math.abs(3 - col));
            score += sign * (val(p) + (Character.toLowerCase(p) == 'p' ? (isWhite(p) ? 6-row : row-1) * 7 : center * 3));
        }
        return white ? score : -score;
    }

    private record Snapshot(char[] board, int ep, boolean wk, boolean wq, boolean bk, boolean bq, boolean white) {}
    private Snapshot snapshot() { return new Snapshot(b.clone(), ep, wk, wq, bk, bq, white); }
    private void restore(Snapshot s) {
        System.arraycopy(s.board(), 0, b, 0, 64);
        ep=s.ep(); wk=s.wk(); wq=s.wq(); bk=s.bk(); bq=s.bq(); white=s.white();
    }
    boolean isKingInCheck() { return inCheck(white); }\n    void start(){legal=moves();}
}
