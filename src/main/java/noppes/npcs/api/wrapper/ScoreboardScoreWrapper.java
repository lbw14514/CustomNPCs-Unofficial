package noppes.npcs.api.wrapper;

import net.minecraft.world.scores.Score;
import net.minecraft.world.scores.ScoreAccess;
import noppes.npcs.api.IScoreboardScore;

public class ScoreboardScoreWrapper implements IScoreboardScore {

   private final ScoreAccess access;
   private final String playerName;
   private final Score rawScore;

   public ScoreboardScoreWrapper(Score score) {
      // 26.1 的 Score 只剩分数值 不再带归属玩家 旧构造仅兼容保留
      this.access = null;
      this.playerName = "";
      this.rawScore = score;
   }

   public ScoreboardScoreWrapper(ScoreAccess access, String playerName) {
      this.access = access;
      this.playerName = playerName;
      this.rawScore = null;
   }

   public int getValue() {
      return this.access != null ? this.access.get() : this.rawScore.value();
   }

   public void setValue(int val) {
      if (this.access != null) {
         this.access.set(val);
      }
      else {
         this.rawScore.value(val);
      }
   }

   public String getPlayerName() {
      return this.playerName;
   }

}
