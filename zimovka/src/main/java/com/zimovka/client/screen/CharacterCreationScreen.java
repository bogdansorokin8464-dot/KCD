package com.zimovka.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.zimovka.character.CharacterPerk;
import com.zimovka.network.ChooseCharacterPerksPacket;
import com.zimovka.network.ZimovkaNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;

/** First-spawn origin selection. A balanced build spends as many points on drawbacks as it earns from them. */
public final class CharacterCreationScreen extends Screen {
 private final Set<CharacterPerk> selected=EnumSet.noneOf(CharacterPerk.class);
 private boolean drawbacks=false; private int scroll=0;
 public CharacterCreationScreen(){super(Component.translatable("screen.zimovka.character_creation"));}
 private List<CharacterPerk> list(){return drawbacks?CharacterPerk.drawbacks():CharacterPerk.positives();}
 private int balance(){return selected.stream().mapToInt(CharacterPerk::points).sum();}
 @Override public boolean isPauseScreen(){return true;}
 @Override public void render(GuiGraphics g,int mx,int my,float delta){
  renderBackground(g);int left=(width-300)/2,top=18;
  g.fill(left,top,left+300,height-18,0xe8171b20);g.fill(left,top,left+300,top+2,0xffbd9b62);
  g.drawCenteredString(font,"SURVIVOR BACKGROUND",width/2,top+10,0xffead9b3);
  g.drawCenteredString(font,"Choose perks: positives cost 1 point; drawbacks refund 1.",width/2,top+27,0xffc4c4c4);
  g.fill(left+18,top+46,left+142,top+67,drawbacks?0xff292b2f:0xff66543d);g.fill(left+158,top+46,left+282,top+67,drawbacks?0xff66543d:0xff292b2f);
  g.drawCenteredString(font,"Strengths (20)",left+80,top+53,0xffffffff);g.drawCenteredString(font,"Drawbacks (20)",left+220,top+53,0xffffffff);
  g.drawString(font,"Points: "+balance()+"  |  Selected: "+selected.size(),left+20,top+75,0xffffdc9b);
  List<CharacterPerk> items=list();int y0=top+91;for(int i=scroll;i<Math.min(items.size(),scroll+8);i++){
   CharacterPerk p=items.get(i);int y=y0+(i-scroll)*16;boolean active=selected.contains(p);g.fill(left+17,y-2,left+283,y+12,active?0xff51452f:0xff25292c);
   g.drawString(font,(active?"[x] ":"[ ] ")+p.title(),left+22,y,active?0xffffdf9b:0xffe5e5e5);
   if(mx>=left+17&&mx<left+283&&my>=y-2&&my<y+12)g.renderTooltip(font,Component.literal(p.description()),mx,my);
  }
  g.drawCenteredString(font,"Click a trait to toggle it · use arrows or mouse wheel to browse",width/2,height-41,0xffaaaaaa);
  int bx=width/2-55,by=height-32;g.fill(bx,by,bx+110,by+19,balance()==0&&!selected.isEmpty()?0xff65583e:0xff333333);g.drawCenteredString(font,"BEGIN",width/2,by+5,0xffffffff);
  super.render(g,mx,my,delta);
 }
 @Override public boolean mouseClicked(double mx,double my,int button){int left=(width-300)/2,top=18;
  if(my>=top+46&&my<top+67){if(mx>=left+18&&mx<left+142){drawbacks=false;scroll=0;return true;}if(mx>=left+158&&mx<left+282){drawbacks=true;scroll=0;return true;}}
  int y0=top+91;List<CharacterPerk> items=list();for(int i=scroll;i<Math.min(items.size(),scroll+8);i++){int y=y0+(i-scroll)*16;if(mx>=left+17&&mx<left+283&&my>=y-2&&my<y+12){CharacterPerk p=items.get(i);if(!selected.remove(p))selected.add(p);return true;}}
  if(mx>=width/2-55&&mx<=width/2+55&&my>=height-32&&my<=height-13){if(!selected.isEmpty()&&balance()==0){ZimovkaNetwork.choosePerks(selected);onClose();}return true;}
  return super.mouseClicked(mx,my,button);
 }
 @Override public boolean mouseScrolled(double x,double y,double amount){scroll=Math.max(0,Math.min(12,scroll+(amount<0?1:-1)));return true;}
 @Override public boolean keyPressed(int key,int scan,int mods){if(key==264||key==265){scroll=Math.max(0,Math.min(12,scroll+(key==264?1:-1)));return true;}return super.keyPressed(key,scan,mods);}
}
