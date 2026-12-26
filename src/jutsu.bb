;=============================================================================
; jutsu.bb - super moves ("jutsu", move 14) of the enemy fighters (Android port)
;
; JUTSU button = BLOCK + SPECIAL with a full super bar. mh.bb calls enemyJutsu() for move 14 of the
; twelve playable enemies. For the fighters in slots 1-4 their block (enemyGuard), dodge (enemyDodge),
; up + special (enemyRise), down + special (enemyDown) and throw (enemyThrow) are here too; the rest is
; still in moves2.bb. Effects: tools/mkfx.py.
;
;   pig         boulder roll      rolls to and fro, ends with a belly flop
;   alien       acid rain         spits acid into the air, then leaps with the claws
;   foot clan   smoke ambush      appears next to the nearest rival, five times
;   shredder    steel tempest     six cuts forward, a rising cut and two blade waves
;   thug        street fury       ten punches, knees and sweeps, then a flying kick
;   red horns   inferno pillars   pillars of fire walk away from him on both sides
;   bowser      lava quake        jump, shock wave on the floor, burning rocks
;   thief       lead storm        eight shots forward, four back, one big last bullet
;   turtle      shell ricochet    fast shell that bounces to and fro
;   joker       bomb carnival     bombs to all sides
;   venom       black eruption    dark spikes break out of the floor under the rivals
;   gray ninja  thunder blade     lightning on the rivals, then a dash with the sword
;
; Rules for new code here: the same as for all moves (online play simulates frames twice): no
; MilliSecs, no buttons, nothing that is loaded or saved. Rand is fine.
;=============================================================================
Dim juX#(30),juMoved(30),juFY(30),juSX#(30),juN(30),juT(30),juPX(30,12),juPY(30,12),juPauses(30),juPauseSeq(30)

Function enemyJutsu(n)
zFace(n)=zBlowDir(n)
zBlowEffect(n)=0 : zBlowStill(n)=0
zBlowSeq(n)=zBlowSeq(n)+1
If zBlowSeq(n) = 1 Then
	zSuperMove(n)=1:zSuperMoveSeq(n)=0	;the picture slides in, the match stands still
	zBlowSeq2(n)=0:juMoved(n)=0:juN(n)=0:juT(n)=0
	juSX(n)=zx(n):juFY(n)=zy(n)
	remImune(n)
EndIf
If zongnd(n)=1 Then juFY(n)=zy(n)
zNoMove(n)=1:zNoJump(n)=1:zjump(n)=0:zjump2(n)=0
zchunkType(n)=20

s=zBlowSeq(n)
Select curGuy(n)
	Case 30:juPig(n,s)
	Case 31:juAlien(n,s)
	Case 32:juFoot(n,s)
	Case 33:juShredder(n,s)
	Case 34:juThug(n,s)
	Case 35:juHorns(n,s)
	Case 38:juBowser(n,s)
	Case 39:juThief(n,s)
	Case 40:juTurtle(n,s)
	Case 42:juJoker(n,s)
	Case 44:juVenom(n,s)
	Case 51:juGray(n,s)
	Default:juEnd(n)
End Select
End Function

;----------- helpers ---------------------------------------------------------------
Function juEnd(n)
zBlowSeq(n)=0:zBlow(n)=0:zBlowSeq2(n)=0:zSuperBar(n)=0
End Function

Function juSnd(s)
If gameSound Then PlaySound s
End Function

;1 = looks to the right, -1 = left
Function juSide(n)
If zBlowDir(n)=2 Then Return 1
Return -1
End Function

Function juTurn(n)
If zBlowDir(n)=2 Then zBlowDir(n)=4 Else zBlowDir(n)=2
zFace(n)=zBlowDir(n) : juMoved(n)=0
End Function

;floor under x, looked for from a little above y downwards; 0 = none (a hole or a wall)
Function juGround(x,y)
For yy=y-26 To y+100 Step 2
	If ImageRectCollide(map,0,0,0,x,yy,1,1) Then
		If yy=y-26 Then Return 0
		Return yy
	EndIf
	For p=1 To platAmount
		If x => xplat(p) And x =< xplat(p)+platWidth(p) And yy => yplat(p) And yy =< yplat(p)+8 Then Return yplat(p)
	Next
Next
Return 0
End Function

;moves v pixels forward. 0 = stands in front of a wall or a hole and stays where he is
Function juStep(n,v#)
s1=juSide(n)
If juMoved(n)=1 And Abs(zx(n)-juX(n)) < .5 Then juMoved(n)=0:Return 0	;a wall stopped the last step
juMoved(n)=0
If juGround(Int(zx(n))+s1*(Int(v)+9),juFY(n))=0 Then Return 0
juX(n)=zx(n) : juMoved(n)=1
movex2(n,zBlowDir(n),v)
Return 1
End Function

;waits at picture "at" of the move until the feet are on the floor
Function juLand(n,at)
If zBlowSeq(n)=at And zongnd(n)=0 And zBlowSeq2(n) < 100 Then
	zBlowSeq2(n)=zBlowSeq2(n)+1 : zBlowSeq(n)=at-1
	Return 0
EndIf
Return 1
End Function

;nearest rival within w x h, 0 = nobody
Function juFoe(n,w,h)
best=0 : bd=99999
For nn=1 To zzamount
	If nn <> n And zon(nn)=1 And zHelper(nn)=0 And zTempShield(nn)=0 And (teamAttack=1 Or zteam(nn) <> zteam(n)) Then
		d=Abs(zx(nn)-zx(n))
		If d =< w And Abs(zy(nn)-zy(n)) =< h And d < bd Then best=nn : bd=d
	EndIf
Next
Return best
End Function

;turns to the nearest rival within w
Function juFace(n,w)
t=juFoe(n,w,80)
If t=0 Then Return
d=4 : If zx(t) > zx(n) Then d=2
If d <> zBlowDir(n) Then juTurn(n)
End Function

;1 = a rival stands right in front of him
Function juClose(n,w)
t=juFoe(n,w,60)
If t=0 Then Return 0
If (zx(t) => zx(n) And zBlowDir(n)=2) Or (zx(t) =< zx(n) And zBlowDir(n)=4) Then Return 1
Return 0
End Function

;the bosses of the adventure hit less hard with it than a player
Function juDmg(n,d)
If zAI(n)=1 And vsMode=0 Then d=(d*2)/3
If d < 1 Then d=1
Return d
End Function

;a hit to both sides; the same rival is hit again after "impact" frames. Lines: juLine / portLine
Function juHit(n,damage,impact,snd)
portHit(n,juDmg(n,damage),impact,0,snd)
zBlowBlockTime(n)=14
zblowback(n)=1
End Function

;how the hit throws: speed away, speed up, time, pictures the rival stands still first
Function juPush(n,h#,v#,t,hold)
zHitMode(n)=2:zHitSpeed#(n)=h:zHitUpSpeed#(n)=v:zHitTime(n)=t:zBlowHold(n)=hold
End Function

;hit line w wide around the place wx, y above the feet
Function juLine(n,wx,w,y)
If zBlowDir(n)=2 Then x=wx-w/2-Int(zx(n)) Else x=Int(zx(n))-wx-w/2
portLine(n,x,w,y)
End Function

;a column of hit lines on the floor at wx,wy
Function juColumn(n,wx,wy,w,h)
yy=Int(zy(n))-wy
For q=4 To h Step 13
	If zblowPamount(n) < 48 Then juLine(n,wx,w,yy+q)
Next
End Function

;thrown thing (acid, bomb, burning rock) with its own speeds
Function juThrow(n,kind,x,y,dir,h#,v#,damage)
old=zGotObj(n)
o=getObj(n,kind)
upkey(n)=0 : downKey(n)=0
objXspeed(o)=h : objYspeed(o)=v
objDamage(o)=juDmg(n,damage)
objMate(o)=n
If kind=9 Then objPic(o,1)=ptPic(56,2):objPic_(o,1)=ptPic(56,2):objPic(o,2)=ptPic(56,3):objPic_(o,2)=ptPic(56,3):objFrameAmount(o)=2:objFrameTime(o)=4
throwObj(n,x,y,dir)
zGotObj(n)=old
Return o
End Function

;throws in a high curve. aim=1: lands where the nearest rival stands now, else h is the speed sideways
Function juLob(n,kind,x,y,dir,h#,up#,damage,aim)
t=0 : If aim Then t=juFoe(n,330,160)
If t > 0 Then
	k#=up*up+.2*(zy(t)-y) : If k < 0 Then k=0
	h=Abs(zx(t)-x)/((up+Sqr(k))*10)		;the engine adds .1 to the falling speed every picture
	dir=4 : If zx(t) > x Then dir=2
EndIf
Return juThrow(n,kind,x,y,dir,h,-up,damage)
End Function

;----------- pig: boulder roll -------------------------------------------------------
Function juPig(n,s)
a=16: b=a+86: c=b+12: d=c+8: e=d+16
zShield(n)=1
If s < a Then
	zani(n)=3:zf(n)=1
	If s Mod 5 = 2 Then makechunk(n,zx(n)+Rand(-14,14),zy(n)+1,2,62)
	If s = 4 Then juSnd(marioFierceSnd)
EndIf
If s => a And s < b Then
	k=s-a
	zani(n)=2
	Select (k/3) Mod 5
		Case 0:zf(n)=5
		Case 1:zf(n)=6
		Case 2:zf(n)=7
		Case 3:zf(n)=4
		Case 4:zf(n)=2
	End Select
	ok=1
	If (zBlowDir(n)=2 And zx(n) > juSX(n)+140) Or (zBlowDir(n)=4 And zx(n) < juSX(n)-140) Then ok=0
	If ok=1 Then
		If juStep(n,4.5)=0 And zongnd(n)=1 And k > 2 Then ok=0
	EndIf
	If ok=0 Then
		juTurn(n)
		quake=1:quakeSeq=0
		makechunk(n,zx(n)-juSide(n)*10,zy(n)-10,2,26)
		juSnd(zHitWallSnd)
	EndIf
	If k Mod 6 = 0 Then makechunk(n,zx(n)-juSide(n)*16,zy(n)+1,2,62)
	If k Mod 12 = 0 Then juSnd(blowSnd)
	juHit(n,8,20,smashSnd):juPush(n,3,1,30,3)
	juLine(n,zx(n),36,5):juLine(n,zx(n),40,15):juLine(n,zx(n),36,26):juLine(n,zx(n),26,36)
EndIf
If s => b And s < c Then
	zani(n)=2:zf(n)=4
	movey(n,-6+(s-b)/3):zNoGrav(n)=1
	If s = b Then remImune(n):juSnd(blowSnd):juFace(n,220)
	If juClose(n,20)=0 Then juStep(n,5)
EndIf
If s => c Then
	If s = c Then
		zani(n)=2:zf(n)=4
		If juLand(n,c)=0 Then
			movey(n,4)
		Else
			quake=1:quakeSeq=0
			juSnd(smashSnd)
			For i=-2 To 2
				makechunk(n,zx(n)+i*30,zy(n)+1,2,62)
			Next
			makechunk(n,zx(n)-24,zy(n),2,26):makechunk(n,zx(n)+24,zy(n),2,26)
		EndIf
	EndIf
	If s => c And s < d Then
		zani(n)=2:zf(n)=0
		If zongnd(n)=1 Then
			juHit(n,18,99,smashSnd):juPush(n,6,5,60,6)
			juLine(n,zx(n),150,4):juLine(n,zx(n),130,14):juLine(n,zx(n),70,28)
		EndIf
	EndIf
	If s => d Then zani(n)=3:zf(n)=1
	If s => e Then juEnd(n)
EndIf
End Function

;----------- alien: acid rain --------------------------------------------------------
Function juAlien(n,s)
a=12: b=a+64: c=b+10: d=c+18: e=d+14
zShield(n)=1
If s < a Then zani(n)=1:zf(n)=2
If s => a And s < b Then
	k=s-a : i=k/8
	zani(n)=6:zf(n)=1
	If k Mod 8 > 4 Then zani(n)=1:zf(n)=2
	If k Mod 8 = 0 Then
		juSnd(blowSnd)
		s1=juSide(n)
		For j=0 To 1
			dir=2 : If (j=0 And s1 < 0) Or (j=1 And s1 > 0) Then dir=4
			o=juLob(n,8,zx(n)+s1*16,zy(n)-34,dir,.5+((i*3) Mod 8)*.42,3.4+(i Mod 4)*.6,10,1-j)
			objHitXspeed(o)=.6 : objHitYspeed(o)=0 : objFallTime(o)=24	;the rain keeps him where he is
			objHitChunk(o)=63 : objPic(o,1)=ptPic(56,1) : objPic_(o,1)=ptPic(56,1)
		Next
		makechunk(n,zx(n)+s1*18,zy(n)-26,zFace(n),63)
	EndIf
	juHit(n,3,22,rashHitSnd):juPush(n,3,1,24,3):zchunkType(n)=63
	portLine(n,-24,54,20):portLine(n,0,30,30):portLine(n,0,30,36)
EndIf
If s => b And s < c Then
	zani(n)=14:zf(n)=1
	If s = b Then remImune(n):juSnd(slashSnd):juFace(n,220)
	movey(n,-1):zNoGrav(n)=1
	juStep(n,2)
EndIf
If s => c And s < d Then
	zani(n)=14:zf(n)=2:zNoGrav(n)=1
	juStep(n,6)
	If s Mod 5 = 0 Then makechunk(n,zx(n)+juSide(n)*34,zy(n)+18,zFace(n),64)
	juHit(n,14,99,slashSnd):juPush(n,2,1,40,8)
	portLine(n,0,50,35):portLine(n,0,50,29):portLine(n,0,24,18)
EndIf
If s => d Then zani(n)=6:zf(n)=3
If s => e Then juEnd(n)
End Function

;----------- foot clan: smoke ambush --------------------------------------------------
Function juFoot(n,s)
a=10: l=17: b=a+l*5: c=b+16
zShield(n)=1
If s < a Then
	zani(n)=14:zf(n)=1
	If s = 5 Then makechunk(n,zx(n),zy(n),2,26):juSnd(shurikenSnd)
EndIf
If s => a And s < b Then
	k=s-a : i=k/l : q=k Mod l
	zNoGrav(n)=1
	If q = 0 Then
		remImune(n)
		makechunk(n,zx(n),zy(n)-8,2,26)
		t=juFoe(n,300,130) : juT(n)=t
		If t > 0 Then
			If i=0 Then juN(n)=1 : If zx(t) > zx(n) Then juN(n)=-1
			sd=juN(n)					;in front of him, behind him, ...
			If i Mod 2 = 1 Then sd=-sd
			tx=Int(zx(t))+sd*26 : g=juGround(tx,zy(t))
			If g=0 Then sd=-sd:tx=Int(zx(t))+sd*26:g=juGround(tx,zy(t))
			If g > 0 Then
				zoldx(n)=zx(n):zoldy(n)=zy(n)
				zx(n)=tx:zy(n)=zy(t)
				If zy(n) > g-1 Then zy(n)=g-1
				checkZvsWall(n,0)
				juFY(n)=g-1
			EndIf
			If zx(t) > zx(n) Then zBlowDir(n)=2 Else zBlowDir(n)=4
			zFace(n)=zBlowDir(n)
		EndIf
		juMoved(n)=0
		makechunk(n,zx(n),zy(n)-8,2,26)
		juSnd(shurikenSnd)
	EndIf
	If juT(n)=0 Then juStep(n,3)	;nobody near: dashes forward
	z1=6:z2=1:z3=2			;punch
	If i=1 Then z1=8:z2=1:z3=2	;flying kick
	If i=2 Or i=4 Then z1=14:z2=2:z3=3	;high kick
	zani(n)=z1:zf(n)=z2
	If q => 5 And q < 13 Then
		zf(n)=z3
		If i < 4 Then
			juHit(n,6,99,mikePunchSnd):juPush(n,.6,0,34,12)
		Else
			juHit(n,14,99,smashSnd):juPush(n,6,6,64,8)
		EndIf
		If z1=6 Then portLine(n,0,30,43):portLine(n,0,30,35):portLine(n,0,18,20)
		If z1=8 Then portLine(n,0,33,20):portLine(n,0,30,13):portLine(n,0,22,28)
		If z1=14 Then portLine(n,0,22,52):portLine(n,0,24,42):portLine(n,0,24,32):portLine(n,0,18,20)
	EndIf
	If q => 13 Then zani(n)=6:zf(n)=4
EndIf
If s => b Then zani(n)=1:zf(n)=0
If s => c Then juEnd(n)
End Function

;----------- shredder: steel tempest --------------------------------------------------
Function juShredder(n,s)
a=12: l=9: b=a+l*6: c=b+15: d=c+1: e=d+12
s1=juSide(n)
If s < b+15 Then zShield(n)=1
If s < a Then zani(n)=10:zf(n)=1
If s => a And s < b Then
	k=s-a : i=k/l : q=k Mod l
	If q = 0 Then juFace(n,90)
	If juClose(n,30)=0 Then juStep(n,3)
	s1=juSide(n)
	Select i Mod 3
		Case 0:zani(n)=10:zf(n)=2:If q > 2 Then zf(n)=3
		Case 1:zani(n)=10:zf(n)=4
		Case 2:zani(n)=6:zf(n)=3:If q > 2 Then zf(n)=4
	End Select
	If q = 2 Then
		remImune(n) : juSnd(slashSnd)
		makechunk(n,zx(n)+s1*26,zy(n)+16-(i Mod 3)*6,zFace(n),64)
	EndIf
	If q > 2 Then
		juHit(n,4,99,slashSnd):juPush(n,2,0,30,8)
		portLine(n,0,32,8):portLine(n,0,44,20):portLine(n,0,48,32):portLine(n,0,44,44):portLine(n,0,30,56)
	EndIf
EndIf
If s => b And s < c Then
	If s = b Then
		remImune(n) : juSnd(slashSnd) : juSnd(highpunchSnd)
		For i=0 To 1
			dir=2 : If i=1 Then dir=4
			o=makeshot(n,61,zx(n)+(1-2*i)*12,zy(n)-4,dir)
			If o > 0 Then shotDamage(o)=juDmg(n,8)
		Next
	EndIf
	zNoGrav(n)=1:movey(n,-4)
	zani(n)=7:zf(n)=1 : If s > b+6 Then zani(n)=10:zf(n)=5
	If (s-b) Mod 5 = 0 Then makechunk(n,zx(n)+s1*20,zy(n)+4,zFace(n),64)
	juHit(n,12,99,slashSnd):juPush(n,4,7,64,8)
	portLine(n,-8,34,16):portLine(n,-4,36,28):portLine(n,0,34,40):portLine(n,0,28,54):portLine(n,0,16,68)
EndIf
If s => c Then
	zani(n)=4:zf(n)=1
	If s = d Then juLand(n,d)
	If s > d Then zani(n)=6:zf(n)=1
EndIf
If s => e Then juEnd(n)
End Function

;----------- thug: street fury ---------------------------------------------------------
Function juThug(n,s)
a=10: l=6: b=a+l*10: c=b+12: d=c+18: e=d+1: f=e+14
If s < d Then zShield(n)=1
If s < a Then zani(n)=6:zf(n)=1
If s => a And s < b Then
	k=s-a : i=k/l : q=k Mod l
	If q = 0 Then juFace(n,80)
	If juClose(n,18)=0 Then juStep(n,3)
	zani(n)=6:zf(n)=2
	If q = 0 Then remImune(n):juSnd(blowSnd)
	If q => 2 Then
		juHit(n,3,99,mikePunchSnd):juPush(n,1,0,26,7)
		Select i Mod 4
			Case 0,2:zani(n)=6:zf(n)=3:portLine(n,0,21,39):portLine(n,0,31,42):portLine(n,0,18,28)
			Case 1:zani(n)=9:zf(n)=1:portLine(n,0,16,24):portLine(n,0,17,31):portLine(n,0,14,40)
			Case 3:zani(n)=9:zf(n)=3:zBlowSound(n)=kickSnd:portLine(n,0,32,3):portLine(n,0,28,8):portLine(n,0,20,16)
		End Select
	EndIf
EndIf
If s => b And s < c Then
	zNoGrav(n)=1:movey(n,-1.5):If juClose(n,24)=0 Then juStep(n,2)
	zani(n)=5:zf(n)=1+(((s-b)/3) Mod 4)
	If s = b Then remImune(n):juSnd(blowSnd)
EndIf
If s => c And s < d Then
	zNoGrav(n)=1:movey(n,1):juStep(n,7)
	zani(n)=8:zf(n)=1
	If s Mod 2 = 0 Then makechunk(n,zx(n)+juSide(n)*24,zy(n)-8,2,24)
	If s Mod 6 = 0 Then makechunk(n,zx(n)-juSide(n)*12,zy(n)-6,2,28)
	juHit(n,16,99,mikeKickSnd):juPush(n,8,4,64,8):zchunkType(n)=10
	portLine(n,0,35,16):portLine(n,0,33,10):portLine(n,0,20,24):portLine(n,0,16,32)
EndIf
If s => d Then
	zani(n)=4:zf(n)=1
	If s = e Then juLand(n,e)
	If s > e Then zani(n)=3:zf(n)=1
EndIf
If s => f Then juEnd(n)
End Function

;----------- red horns: inferno pillars -------------------------------------------------
Function juHorns(n,s)
a=22: l=7: m=7: b=a+l*m+14: c=b+10
zShield(n)=1
If s < a Then
	zani(n)=1:zf(n)=((s/3) Mod 2)
	If s Mod 2 = 0 Then makechunk(n,zx(n)+Rand(-20,20),zy(n)-Rand(0,30),2,24)
	If s = 6 Then juSnd(fireHitSnd)
Else
	zani(n)=6:zf(n)=1
EndIf
If s => a And s < b Then
	k=s-a : i=k/l
	If k Mod l = 0 And i < m Then
		quake=1:quakeSeq=0
		juSnd(fireHitSnd)
		For j=0 To 1
			x=Int(zx(n))+(1-2*j)*(34+i*36)
			g=juGround(x,juFY(n))
			juPX(n,j*6+(i Mod 3)+1)=x : juPY(n,j*6+(i Mod 3)+1)=g
			If g > 0 Then makechunk(n,x,g+2,2,65)
		Next
	EndIf
	;the pillars of the last 14 pictures burn
	juHit(n,12,15,fireHitSnd):juPush(n,5,1,44,2):zchunkType(n)=7
	For q=0 To 1
		If i-q => 0 And i-q < m Then
			For j=0 To 1
				p=j*6+((i-q) Mod 3)+1
				If juPY(n,p) > 0 Then juColumn(n,juPX(n,p),juPY(n,p),38,90)
			Next
		EndIf
	Next
EndIf
If s => c Then juEnd(n)
End Function

;----------- bowser: lava quake -----------------------------------------------------------
Function juBowser(n,s)
a=10: b=a+15: c=b+6: d=c+1: e=d+30: f=e+12
zShield(n)=1
If s < a Then zani(n)=1:zf(n)=0
If s => a And s < b Then
	zani(n)=4:zf(n)=1:zNoGrav(n)=1:movey(n,-6)
	If s = a Then juSnd(marioFierceSnd)
	If zHitHead(n)=1 Then zBlowSeq(n)=b
EndIf
If s => b And s < d Then zani(n)=4:zf(n)=1:zNoGrav(n)=1
If s => c And s =< d Then
	juHit(n,14,99,marioFierceSnd):juPush(n,4,4,60,6)
	portLine(n,-36,76,4):portLine(n,-36,76,16):portLine(n,-30,64,30)
EndIf
If s = d Then
	zani(n)=4:zf(n)=1
	If juLand(n,d)=0 Then
		zNoGrav(n)=1:movey(n,7)
	Else
		quake=1:quakeSeq=0
		remImune(n)
		juSnd(smashSnd):juSnd(zHitWallSnd)
		makechunk(n,zx(n)-15,zy(n),zface(n),16):makechunk(n,zx(n)+15,zy(n),zface(n),16)
		For i=0 To 7			;burning rocks fly out of the floor
			dir=2 : If i Mod 2 = 1 Then dir=4
			juThrow(n,19,zx(n)+(1-2*(i Mod 2))*(20+i*3),zy(n)-20,dir,.7+(i/2)*.85,-6.4+(i/2)*.5,9)
		Next
	EndIf
EndIf
If s > d And s < e Then
	k=s-d-1 : i=k/4
	zani(n)=1:zf(n)=0
	If k Mod 4 = 0 And i < 7 Then
		For j=0 To 1
			x=Int(zx(n))+(1-2*j)*(36+i*32)
			g=juGround(x,juFY(n))
			juPX(n,j*6+(i Mod 3)+1)=x : juPY(n,j*6+(i Mod 3)+1)=g
			If g > 0 Then makechunk(n,x,g+1,2,62):makechunk(n,x,g+1,2,9)
		Next
		If i Mod 2 = 0 Then quake=1:quakeSeq=0
	EndIf
	juHit(n,12,40,fireHitSnd):juPush(n,3,6,60,4):zchunkType(n)=7
	For q=0 To 1
		If i-q => 0 And i-q < 7 Then
			For j=0 To 1
				p=j*6+((i-q) Mod 3)+1
				If juPY(n,p) > 0 Then juColumn(n,juPX(n,p),juPY(n,p),36,32)
			Next
		EndIf
	Next
EndIf
If s => e Then zani(n)=1:zf(n)=0
If s => f Then juEnd(n)
End Function

;----------- thief: lead storm ---------------------------------------------------------------
Function juThief(n,s)
a=16: l=5: m=8: b=a+l*m: b2=b+8: c=b2+l*4: d=c+26: e=d+18
If s < d Then zShield(n)=1
zani(n)=6:zf(n)=3
If s < 8 Then zf(n)=1
If s => 8 And s < a Then zf(n)=2
fire=-1
If s => a And s < b Then fire=s-a
If s = b Then juTurn(n)
If s => b2 And s < c Then fire=s-b2
If fire => 0 Then
	If fire Mod l < 3 Then zf(n)=4
	If fire Mod l = 0 Then juBullet(n,10,4,((fire*3) Mod 11)-1):juSnd(gotShotSnd)
EndIf
If s = c Then
	juTurn(n)
	juFace(n,600)
EndIf
If s => c And s < d Then
	zf(n)=2
	If s Mod 3 = 0 Then makechunk(n,zx(n)+juSide(n)*12+Rand(-6,6),zy(n)-58+Rand(-6,6),2,13)
EndIf
If s = d Then
	juBullet(n,62,20,8)
	juSnd(explodeSnd)
	quake=1:quakeSeq=0
EndIf
If s => d Then
	zf(n)=4
	If s < d+6 Then zBlowDir(n)=6-zBlowDir(n):juStep(n,2):zBlowDir(n)=6-zBlowDir(n)	;recoil
	If s > d+9 Then zf(n)=3
EndIf
If s => e Then juEnd(n)
End Function

Function juBullet(n,kind,damage,dy)
s1=juSide(n)
o=makeshot(n,kind,zx(n)+s1*18,zy(n)-zheight(n)+5+dy,zBlowDir(n))
If o > 0 Then shotDamage(o)=juDmg(n,damage)
makechunk(n,zx(n)+s1*27,zy(n)-38+dy,zBlowDir(n),50)
End Function

;----------- turtle: shell ricochet --------------------------------------------------------------
Function juTurtle(n,s)
a=16: b=a+130: c=b+16
zShield(n)=1
If s < 8 Then zani(n)=6:zf(n)=1
If s => 8 And s < a Then zani(n)=6:zf(n)=2
If s = a Then juSnd(blowSnd):juSX(n)=zx(n)
If s => a And s < b Then
	k=s-a
	zani(n)=6:zf(n)=3+((k/3) Mod 3)
	far=0
	If zBlowDir(n)=2 And zx(n) > juSX(n)+150 Then far=1
	If zBlowDir(n)=4 And zx(n) < juSX(n)-150 Then far=1
	If far=0 And juStep(n,7)=0 And (zongnd(n)=1 Or juN(n) > 0) Then far=1
	If far=1 Then
		juTurn(n)
		remImune(n)
		juN(n)=9			;every turn is a hop
		juSnd(tucupSnd)
		makechunk(n,zx(n)-juSide(n)*8,zy(n)-6,2,1)
	EndIf
	If juN(n) > 0 Then juN(n)=juN(n)-1:zNoGrav(n)=1:movey(n,-4)
	If k Mod 4 = 0 Then makechunk(n,zx(n)-juSide(n)*10,zy(n)-2,2,28)
	juHit(n,10,24,tucupSnd):juPush(n,2,1,34,3)
	juLine(n,zx(n),22,3):juLine(n,zx(n),24,9):juLine(n,zx(n),18,15)
EndIf
If s => b And s < b+8 Then zani(n)=6:zf(n)=2
If s => b+8 Then zani(n)=6:zf(n)=1
If s => c Then juEnd(n)
End Function

;----------- joker: bomb carnival --------------------------------------------------------------------
Function juJoker(n,s)
a=20: l=7: m=11: b=a+l*m: c=b+26
If s < b+6 Then zShield(n)=1
If s < a Then
	zani(n)=6:zf(n)=1 : If (s/4) Mod 2 = 1 Then zf(n)=6
	If s = 2 Then juSnd(jokerSnd)
EndIf
If s => a And s < b Then
	k=s-a : i=k/l : q=k Mod l
	zani(n)=10:zf(n)=6 : If q > 1 Then zf(n)=7
	If q > 4 Then zf(n)=8
	If q = 2 Then
		juSnd(blowSnd)
		s1=juSide(n) : dir=zBlowDir(n)
		If i Mod 3 = 2 Then dir=6-dir:s1=-s1
		o=juLob(n,9,zx(n)+s1*15,zy(n)-30,dir,.8+((i*4) Mod 11)*.33,3+(i Mod 4)*.6,12,(i Mod 3) <> 2)
		objHitXspeed(o)=.8 : objHitYspeed(o)=1 : objFallTime(o)=30
	EndIf
EndIf
If s = b Then
	juSnd(jokerSnd)
	For i=0 To 1
		dir=2 : If i=1 Then dir=4
		o=juThrow(n,9,zx(n)+(1-2*i)*14,zy(n)-34,dir,1.1,-5.5,12)
		objHitXspeed(o)=3 : objHitYspeed(o)=5 : objFallTime(o)=50
	Next
EndIf
If s => b Then zani(n)=6:zf(n)=1 : If ((s-b)/4) Mod 2 = 1 Then zf(n)=6
If s => c Then juEnd(n)
End Function

;----------- venom: black eruption ---------------------------------------------------------------------
Function juVenom(n,s)
a=14: l=22: b=a+l*3: c=b+30: d=c+12
zShield(n)=1
If s < a Then zani(n)=15:zf(n)=5
If s => a And s < c Then zani(n)=15:zf(n)=4	;both hands in the floor
If s => c Then zani(n)=15:zf(n)=5
If s = a Then juSnd(smashSnd)

If s => a And s < b Then
	k=s-a
	If k Mod l = 0 Then			;a spike under every rival (or in front, if nobody is near)
		quake=1:quakeSeq=0
		juSnd(slashSnd)
		remImune(n)
		cnt=0
		For nn=1 To zzamount
			If cnt < 6 And nn <> n And zon(nn)=1 And zHelper(nn)=0 And (teamAttack=1 Or zteam(nn) <> zteam(n)) Then
				If Abs(zx(nn)-zx(n)) < 260 And Abs(zy(nn)-zy(n)) < 100 Then
					cnt=juSpike(n,cnt,Int(zx(nn)),Int(zy(nn)))
				EndIf
			EndIf
		Next
		If cnt=0 Then
			cnt=juSpike(n,cnt,Int(zx(n))+juSide(n)*(50+(k/l)*44),juFY(n))
			cnt=juSpike(n,cnt,Int(zx(n))-juSide(n)*(50+(k/l)*44),juFY(n))
		EndIf
		juN(n)=cnt
	EndIf
	If k Mod l > 2 And k Mod l < 14 Then juSpikeHit(n,7,.6,2)
EndIf
If s => b And s < c Then
	k=s-b
	If k = 0 Then remImune(n):juN(n)=0:juSnd(smashSnd)
	If k Mod 3 = 0 And k < 15 Then		;the last eruption runs to both sides
		quake=1:quakeSeq=0
		cnt=juN(n)
		cnt=juSpike(n,cnt,Int(zx(n))+44+k*14,juFY(n))
		cnt=juSpike(n,cnt,Int(zx(n))-44-k*14,juFY(n))
		juN(n)=cnt
		If k Mod 6 = 0 Then juSnd(slashSnd)
	EndIf
	If k > 2 And k < 24 Then juSpikeHit(n,14,5,6)
EndIf
If s => d Then juEnd(n)
End Function

;new spike at x on the floor near y; returns the new number of spikes
Function juSpike(n,cnt,x,y)
g=juGround(x,y)
If g=0 Or cnt => 12 Then Return cnt
cnt=cnt+1
juPX(n,cnt)=x : juPY(n,cnt)=g
makechunk(n,x,g+2,2+2*(cnt Mod 2),60)
Return cnt
End Function

Function juSpikeHit(n,damage,h#,v#)
juHit(n,damage,99,slashSnd):juPush(n,h,v,56,5)
For i=1 To juN(n)
	If zblowPamount(n) < 44 Then
		yy=Int(zy(n))-juPY(n,i)
		juLine(n,juPX(n,i),30,yy+6):juLine(n,juPX(n,i),24,yy+30):juLine(n,juPX(n,i),16,yy+54):juLine(n,juPX(n,i),8,yy+78)
	EndIf
Next
End Function

;----------- gray ninja: thunder blade -------------------------------------------------------------------
Function juGray(n,s)
a=16: l=11: b=a+l*5: c=b+8: d=c+16: e=d+16
s1=juSide(n)
If s < d Then zShield(n)=1
If s < b Then
	zani(n)=14:zf(n)=1		;sword up
	If s = 4 Then juSnd(swordSnd):makechunk(n,zx(n)+s1*18,zy(n)-68,2,61)
	If s Mod 6 = 0 Then makechunk(n,zx(n)+s1*18,zy(n)-60,2,31)
EndIf
If s => a And s < b Then
	k=s-a : i=k/l
	If k Mod l = 0 Then
		remImune(n)
		t=juFoe(n,280,140)
		If t > 0 Then
			x=Int(zx(t)) : y=Int(zy(t))
		Else
			x=Int(zx(n))+s1*(50+i*36) : y=juFY(n)
		EndIf
		g=juGround(x,y) : If g=0 Then g=y
		juPX(n,1)=x : juPY(n,1)=g : juN(n)=1
		makechunk(n,x,g+2,2,61)
		makechunk(n,x,g-2,2,31)
		quake=1:quakeSeq=0
		juSnd(explodeSnd)
	EndIf
	If k Mod l > 0 And k Mod l < 9 Then
		juHit(n,6,99,ddHitSnd):juPush(n,.6,1,34,8):zchunkType(n)=31
		juColumn(n,juPX(n,1),juPY(n,1),26,130)
	EndIf
EndIf
If s => b And s < c Then
	If s = b Then
		juFace(n,400)
		remImune(n)
	EndIf
	zani(n)=6:zf(n)=1
EndIf
If s = c Then juSnd(swordSnd):juSnd(slashSnd)
If s => c And s < d Then
	zani(n)=6:zf(n)=2
	juStep(n,8)
	If s Mod 2 = 0 Then makechunk(n,zx(n)-juSide(n)*Rand(0,30),zy(n)-Rand(0,36),2,31)
	juHit(n,14,99,slashSnd):juPush(n,7,4,64,8):zchunkType(n)=31
	portLine(n,0,45,39):portLine(n,0,43,33):portLine(n,0,26,20):portLine(n,0,20,8)
EndIf
If s => d Then zani(n)=6:zf(n)=3
If s => e Then juEnd(n)
End Function

;----------- block and dodge -------------------------------------------------------------------------
; The 0.96 enemies had no block: the button started an attack (thief shot, turtle span, red horns threw
; fire ...) or nothing at all. These are the block and the dodge roll of the normal characters. The
; picture (13,1) of those who have none in gfx/ is chosen in loadPics (mh2.bb).
Function enemyGuard(n)
zFace(n)=zBlowDir(n)
zBlowEffect(n)=0 : zBlowStill(n)=0
zBlowSeq(n)=zBlowSeq(n)+1
zNoMove(n)=1:zNoJump(n)=1
zBlock(n)=1:zani(n)=13:zf(n)=1
If blockKey(n)=0 And zBlocked(n)=0 Then zBlowSeq(n)=0:zBlow(n)=0
End Function

;block + left / right: same time, distance and protection as the roll of the normal characters
Function enemyDodge(n)
zFace(n)=zBlowDir(n)
zBlowEffect(n)=0 : zBlowStill(n)=0
zBlowSeq(n)=zBlowSeq(n)+1
s=zBlowSeq(n) : g=curGuy(n)
a=7:b=15:c=20:d=25:e=30:f=37
zheight(n)=zduckHeight(n)
zNoMove(n)=1:zNoJump(n)=1
If s = a Then
	juSnd(shotwallsnd)
	If zongnd(n)=1 Then makechunk(n,zx(n)-juSide(n)*8,zy(n)+1,2,62)
EndIf
If s =< a Then dgPic(n,g,0)
If s > a And s =< b Then dgPic(n,g,1):moveX(n,zBlowDir(n),2)
If s > b And s =< c Then dgPic(n,g,2):moveX(n,zBlowDir(n),3)
If s > c And s =< d Then dgPic(n,g,3):moveX(n,zBlowDir(n),3)
If s > d And s =< e Then dgPic(n,g,4):moveX(n,zBlowDir(n),2)
If s > e Then dgPic(n,g,0):moveX(n,zBlowDir(n),1)
If s > a And s =< e Then zShield(n)=1
If s > f Then zBlowSeq(n)=0:zBlow(n)=0:zShield(n)=0
End Function

;k = 0 start and end, 1-4 on the way
Function dgPic(n,g,k)
z1=3 : z2=1
If k > 0 Then z1=5 : z2=k
Select g
	Case 30		;rolls like in his jutsu
		If k > 0 Then z1=2
		If k = 1 Then z2=5
		If k = 2 Then z2=6
		If k = 3 Then z2=7
		If k = 4 Then z2=4
	Case 31		;curls up, then leaps
		If k = 0 Then z1=6:z2=3
		If k > 0 Then z1=14:z2=1
	Case 35,38,39,42	;no ducking or rolling pictures: a quick run
		z1=1 : z2=0
		If k > 0 Then z2=1+((k-1) Mod 3)
	Case 40		;spins in the shell
		z1=6 : z2=2
		If k > 0 Then z2=3+((k-1) Mod 3)
End Select
zani(n)=z1:zf(n)=z2
End Function

;----------- items ----------------------------------------------------------------------------------
; Pick up, throw, club and gun with the times, reach and damage of the normal characters. The enemies
; had none of these moves: ATTACK on top of an item was just one more attack (joker threw a bomb).
; For the fighters in the slots 1-4 that a person plays; the CPU still leaves items alone.
Global itUX,itUY,itSX,itGX,itGY	;club raised, club down (x), gun: where the item is drawn, see itPos
Function enemyItem(n)
zFace(n)=zBlowDir(n)
zBlowEffect(n)=0
If zBlowStill(n)=1 Then
	zBlowStillSeq(n)=zBlowStillSeq(n)+1
	If zBlowStillSeq(n) > zBlowStillTime(n) Then zBlowStill(n)=0
Else
	zBlowSeq(n)=zBlowSeq(n)+1
EndIf
zchunkType(n)=20
s=zBlowSeq(n) : g=curGuy(n) : s1=juSide(n) : o=zGotObj(n)
itPos(g)

Select zCurBlow(n)
Case 13		;pick up
	If zongnd(n)=1 Then zNoMove(n)=1:zNoJump(n)=1
	itPic(n,g,1)
	If s = 2 Then
		For i=1 To objAmount
			If obj(i)=1 And objTaken(i)=0 And objHurt(i)=0 And xobj(i) => zx(n)-14 And xobj(i) =< zx(n)+14 And yobj(i) => zy(n)-20 And yobj(i) =< zy(n)+3 Then
				objOwner(i)=n
				zGotObj(n)=i
				objData(i,n)
				objThrow(i)=0:objTaken(i)=1
				juSnd(pickupSnd)
				makeChunk(n,zx(n),zy(n)-8,2,15)
				If objEat(i) > 0 Then objConsume(i,n)
				Exit
			EndIf
		Next
	EndIf
	If s => 8 Then zBlowSeq(n)=0:zBlow(n)=0:zBlowStill(n)=0

Case 6		;throw
	If zongnd(n)=1 Then zNoMove(n)=1:zNoJump(n)=1
	itPic(n,g,2)
	If s => 3 Then itPic(n,g,3)
	If s = 3 And o > 0 Then
		throwObj(n,zx(n),zy(n)-20,zFace(n))
		juSnd(throwsnd)
	EndIf
	If s => 8 Then zBlowSeq(n)=0:zBlow(n)=0:zBlowStill(n)=0

Case 11		;club
	a=12:b=22:c=29:d=50:e=55
	zNoMove(n)=1:zNoJump(n)=1
	extraDraw(n)=1:drawObjOnZ(n)=0:eAni(n)=1
	If s = a And zBlowStill(n)=0 Then juSnd(voosnd)
	If s < b Or s > d Then
		itPic(n,g,2)
		ef(n)=2:xED(n)=itUX:yED(n)=itUY
	Else
		itPic(n,g,4)
		ef(n)=4:xED(n)=itSX-1:yED(n)=6
	EndIf
	If s => b And s =< c Then
		ef(n)=3:xED(n)=itSX:yED(n)=7
		x=itSX-57	;the lines go with the picture of the club
		zblowPamount(n)=6
		itLine(n,1,40+x,4,32)
		itLine(n,2,x,26,88)
		itLine(n,3,x,16,88)
		itLine(n,4,x,36,85)
		itLine(n,5,x,46,75)
		itLine(n,6,x-5,56,67)
		zHitMode(n)=0:zBlowHold(n)=10
		zBlowDamage(n)=25:zBlowEffect(n)=1:zBlowImpact(n)=99:zBlowStillTime(n)=13:zBlowBlockTime(n)=35
		zChunkType(n)=5
		zBlowSound(n)=smashsnd
	EndIf
	If s > e Then zBlowSeq(n)=0:zBlow(n)=0:zBlowStill(n)=0

Case 12		;gun
	zNoMove(n)=1:zNoJump(n)=1
	itPic(n,g,5)
	extraDraw(n)=1:drawObjOnZ(n)=0:eAni(n)=zCurWeapon(n)
	ef(n)=1:xED(n)=itGX:yED(n)=itGY
	If s > 8 And s =< 22 Then ef(n)=2
	If s = 1 Then
		If shotsfired(o) < objAmmo(o) Then
			shotsfired(o)=shotsfired(o)+1
			juSnd(shotFireSound(n))
			y=zy(n)-itGY-4
			makeshot(n,zShootThis(n),zx(n)+s1*(itGX+5),y,zFace(n))
			makechunk(n,zx(n)+s1*(itGX+9),y,2,50)
		Else
			juSnd(shotwallsnd)
		EndIf
	EndIf
	If s =< 8 Then
		dir=2 : If zBlowDir(n)=2 Then dir=4
		zDuck(n)=0 : moveX(n,dir,zPushedForce(n))
	EndIf
	If s > 28 Then zBlowSeq(n)=0:zBlow(n)=0:zBlowStill(n)=0
End Select
End Function

Function itLine(n,k,x,y,w)
xblow(n,k)=x:yblow(n,k)=y:wblow(n,k)=w:hblow(n,k)=1
End Function

;k = 1 pick up, 2 arm back / club raised, 3 let go, 4 club down, 5 gun
Function itPic(n,g,k)
z1=1 : z2=0
Select g
	Case 30		;pig
		If k=1 Then z1=3:z2=1
		If k=2 Then z1=1:z2=2
		If k=3 Then z1=6:z2=1
		If k=4 Then z1=6:z2=1
		If k=5 Then z1=1:z2=1
	Case 31		;alien
		If k=1 Then z1=6:z2=3
		If k=2 Then z1=6:z2=3
		If k=3 Then z1=6:z2=1
		If k=4 Then z1=1:z2=2
		If k=5 Then z1=1:z2=0
	Case 32		;foot clan
		If k=1 Then z1=8:z2=1
		If k=2 Then z1=6:z2=1
		If k=3 Then z1=6:z2=2
		If k=4 Then z1=6:z2=3
		If k=5 Then z1=6:z2=1
	Case 33		;shredder
		If k=1 Then z1=3:z2=1
		If k=2 Then z1=15:z2=1
		If k=3 Then z1=15:z2=2
		If k=4 Then z1=15:z2=2
		If k=5 Then z1=6:z2=2
	Case 34		;thug
		If k=1 Then z1=3:z2=1
		If k=2 Then z1=6:z2=1
		If k=3 Then z1=6:z2=3
		If k=4 Then z1=3:z2=1
		If k=5 Then z1=6:z2=2
	Case 35		;red horns
		If k=1 Then z1=1:z2=0
		If k=2 Then z1=1:z2=0
		If k=3 Then z1=6:z2=1
		If k=4 Then z1=6:z2=1
		If k=5 Then z1=6:z2=1
	Case 38		;bowser
		If k=1 Then z1=1:z2=0
		If k=2 Then z1=1:z2=1
		If k=3 Then z1=10:z2=1
		If k=4 Then z1=10:z2=1
		If k=5 Then z1=1:z2=0
	Case 39		;thief
		If k=1 Then z1=1:z2=1
		If k=2 Then z1=6:z2=2
		If k=3 Then z1=6:z2=3
		If k=4 Then z1=1:z2=1
		If k=5 Then z1=1:z2=0
	Case 40		;turtle
		If k=1 Then z1=6:z2=1
		If k=2 Then z1=1:z2=1
		If k=3 Then z1=6:z2=1
		If k=4 Then z1=1:z2=2
		If k=5 Then z1=1:z2=0
	Case 42		;joker
		If k=1 Then z1=6:z2=6
		If k=2 Then z1=10:z2=8
		If k=3 Then z1=6:z2=4
		If k=4 Then z1=6:z2=5
		If k=5 Then z1=6:z2=4
	Case 44		;venom
		If k=1 Then z1=3:z2=1
		If k=2 Then z1=15:z2=3
		If k=3 Then z1=15:z2=4
		If k=4 Then z1=15:z2=4
		If k=5 Then z1=6:z2=1
End Select
zani(n)=z1:zf(n)=z2
End Function

Function itPos(g)
itUX=0:itUY=20:itSX=50:itGX=20:itGY=20
Select g
	Case 30:itUX=-8:itUY=18:itSX=42:itGX=16:itGY=17
	Case 31:itUX=-2:itUY=20:itSX=46:itGX=24:itGY=14
	Case 32:itUX=-12:itUY=20:itSX=50:itGX=25:itGY=26
	Case 33:itUX=10:itUY=40:itSX=50:itGX=28:itGY=22
	Case 34:itUX=-14:itUY=24:itSX=42:itGX=20:itGY=22
	Case 35:itUX=-12:itUY=24:itSX=40:itGX=22:itGY=26
	Case 38:itUX=16:itUY=24:itSX=62:itGX=34:itGY=17
	Case 39:itUX=8:itUY=42:itSX=42:itGX=22:itGY=27
	Case 40:itUX=0:itUY=10:itSX=46:itGX=18:itGY=9
	Case 42:itUX=8:itUY=28:itSX=46:itGX=34:itGY=27
	Case 44:itUX=-24:itUY=44:itSX=70:itGX=30:itGY=28
End Select
End Function

;where an item is carried while standing and walking
Function itHand(n)
x=8 : y=20
Select curGuy(n)
	Case 30:x=10:y=17	;pig
	Case 31:x=14:y=13	;alien
	Case 32:x=11:y=20	;foot clan
	Case 33:x=10:y=25	;shredder
	Case 34:x=8:y=18	;thug
	Case 35:x=20:y=20	;red horns
	Case 38:x=28:y=17	;bowser
	Case 39:x=12:y=27	;thief
	Case 40:x=13:y=9	;turtle
	Case 42:x=8:y=19	;joker
	Case 44:x=26:y=18	;venom
End Select
For i=0 To 3
	zxHand(n,i)=x:zyHand(n,i)=y
Next
End Function

;----------- up + special ---------------------------------------------------------------------------
; The rising attack every normal fighter has: up through thin platforms, a little forward, once per
; jump (the move only ends on the floor), about 80 pixels high. For the fighters in the slots 1-4; the
; enemies of the adventure keep what they did before, and gray ninja has the sword spin of gaiden.
Function enemyRise(n)
zFace(n)=zBlowDir(n)
zBlowEffect(n)=0 : zBlowStill(n)=0
zBlowSeq(n)=zBlowSeq(n)+1
s=zBlowSeq(n) : g=curGuy(n)
a=5 : b=a+24 : k=s-a
zNoJump(n)=1:zjump(n)=0:zJumping(n)=0
zchunkType(n)=20
s1=juSide(n)
x=Int(zx(n)) : y=Int(zy(n))

If s < a Then			;crouches, or gathers himself in the air
	If s=1 Then remImune(n)
	zNoMove(n)=1:zNoGrav(n)=1
	juRisePic(n,g,-1)
	Return
EndIf

If s < b Then
	If s = a Then juRiseStart(n,g,x,y)
	ztopspeed(n)=1
	zNoGrav(n)=1:zantiplat(n)=1
	v#=5
	If k > 7 Then v=3.5
	If k > 15 Then v=1.5
	movey(n,-v)
	movex2(n,zBlowDir(n),1)
	juRisePic(n,g,k)
	Select g
		Case 30			;pig: rolls upwards like a ball
			juHit(n,4,9,smashSnd):juPush(n,1.5,3,40,3)
			juLine(n,x,34,5):juLine(n,x,38,15):juLine(n,x,34,26):juLine(n,x,26,36)
		Case 31			;alien: leaps with the claw stretched out
			If k Mod 6 = 0 Then makechunk(n,x-s1*14,y,2,63)
			juHit(n,9,99,slashSnd):juPush(n,3,4,50,6)
			portLine(n,0,34,40):portLine(n,0,48,33):portLine(n,0,30,24):portLine(n,-10,30,12)
		Case 32			;foot clan: rising high kick
			juHit(n,9,99,mikeKickSnd):juPush(n,2,5,54,6)
			portLine(n,0,22,54):portLine(n,0,24,43):portLine(n,0,24,32):portLine(n,-6,26,16)
		Case 33			;shredder: claw thrust, then both claws up
			If k Mod 8 = 2 Then makechunk(n,x+s1*18,y+4,zFace(n),64)
			juHit(n,5,11,slashSnd):juPush(n,1.5,4,46,5)
			portLine(n,-4,32,18):portLine(n,0,32,32):portLine(n,0,28,46):portLine(n,0,16,62)
		Case 34			;thug: jumping knee
			juHit(n,9,99,kickSnd):juPush(n,3,5,54,8):zchunkType(n)=10
			portLine(n,-4,22,14):portLine(n,0,20,26):portLine(n,0,18,40)
		Case 35			;red horns: a flame lifts him
			makechunk(n,x+Rand(-10,10),y+Rand(0,8),2,24)
			juHit(n,3,8,fireHitSnd):juPush(n,1,3,40,3):zchunkType(n)=7
			juLine(n,x,34,0):juLine(n,x,34,12):juLine(n,x,30,26):juLine(n,x,24,42)
		Case 38			;bowser: heavy leap
			juHit(n,12,99,marioFierceSnd):juPush(n,4,4,56,8)
			juLine(n,x,70,10):juLine(n,x,66,26):juLine(n,x,54,42):juLine(n,x,40,56)
		Case 39,42		;thief, joker: thrown up by an explosion under the feet
			If k < 7 Then
				juHit(n,10,99,explodeSnd):juPush(n,4,5,56,6):zchunkType(n)=26
				juLine(n,x,64,0):juLine(n,x,60,-10+k*5):juLine(n,x,50,14):juLine(n,x,30,30)
			EndIf
			If k < 14 And k Mod 2 = 0 Then makechunk(n,x+Rand(-5,5),y+4,2,28)
		Case 40			;turtle: the spinning shell shoots up
			If k Mod 4 = 0 Then makechunk(n,x,y+2,2,28)
			juHit(n,4,8,tucupSnd):juPush(n,1,3,40,3)
			juLine(n,x,24,3):juLine(n,x,26,9):juLine(n,x,22,15)
		Case 44			;venom: claw from below
			If k = 3 Then makechunk(n,x+s1*22,y+2,zFace(n),64)
			juHit(n,11,99,slashSnd):juPush(n,2,5,54,8)
			If k < 6 Then portLine(n,0,46,36):portLine(n,0,43,49):portLine(n,0,32,61) Else portLine(n,-4,26,30):portLine(n,0,22,49):portLine(n,0,22,62):portLine(n,0,17,75)
	End Select
	If zHitHead(n)=1 Then zBlowSeq(n)=b
	Return
EndIf

zani(n)=4:zf(n)=1		;falls: may steer, can not attack before he stands
ztopspeed(n)=1
If zongnd(n)=1 Or s > b+90 Then zBlowSeq(n)=0:zBlowSeq2(n)=0:zBlow(n)=0
End Function

;picture of the rising attack, k = pictures since the take-off (-1 = before it)
Function juRisePic(n,g,k)
z1=4 : z2=1
Select g
	Case 30
		z1=3
		If k => 0 Then
			z1=2
			Select (k/3) Mod 5
				Case 0:z2=5
				Case 1:z2=6
				Case 2:z2=7
				Case 3:z2=4
				Case 4:z2=2
			End Select
		EndIf
	Case 31
		z1=14 : If k => 3 Then z2=2
	Case 32
		z1=14 : z2=2 : If k => 2 Then z2=3
	Case 33
		z1=3
		If k => 0 Then z1=7
		If k => 6 Then z1=10:z2=5
	Case 34
		z1=3
		If k => 0 Then z1=9
		If k > 15 Then z1=5:z2=1+(((k-16)/2) Mod 4)
	Case 35
		z1=6
	Case 39
		z1=6 : z2=2
	Case 40
		z1=6 : If k => 0 Then z2=3+((k/3) Mod 3)
	Case 42
		z1=6 : z2=6 : If k => 0 Then z1=10:z2=8
	Case 44
		z1=14
		If k => 0 Then z2=2
		If k => 2 Then z2=3
		If k => 6 Then z1=7:z2=1
End Select
zani(n)=z1:zf(n)=z2
End Function

;dust, fire or smoke and the sound of the take-off
Function juRiseStart(n,g,x,y)
Select g
	Case 32:makechunk(n,x,y-8,2,26):juSnd(shurikenSnd)
	Case 35
		juSnd(fireHitSnd)
		q=juGround(x,y) : If q > 0 And q < y+30 Then makechunk(n,x,q+2,2,65)
	Case 39,42
		juSnd(explodeSnd) : quake=1 : quakeSeq=0
		makechunk(n,x-12,y+2,2,26):makechunk(n,x+12,y+2,2,26)
		If zongnd(n)=1 Then makechunk(n,x,y+2,2,30)
	Default
		juSnd(blowSnd)
		If zongnd(n)=1 Then makechunk(n,x-14,y+1,2,62):makechunk(n,x+14,y+1,2,62)
End Select
End Function

;----------- down + special -------------------------------------------------------------------------
; A move of its own for everybody. Before, the button gave the same as SPECIAL alone or as the low
; attack. Slots 1-4 only, like the rising attack; gray ninja has the dash of gaiden.
Function enemyDown(n)
zFace(n)=zBlowDir(n)
zBlowEffect(n)=0 : zBlowStill(n)=0
zBlowSeq(n)=zBlowSeq(n)+1
s=zBlowSeq(n)
If s = 1 Then
	zBlowSeq2(n)=0:juMoved(n)=0:juN(n)=0:juT(n)=0
	juSX(n)=zx(n):juFY(n)=zy(n)
	remImune(n)
EndIf
If zongnd(n)=1 Then juFY(n)=zy(n)
zNoMove(n)=1:zNoJump(n)=1:zjump(n)=0:zjump2(n)=0
zchunkType(n)=20
s1=juSide(n)
x=Int(zx(n)) : y=Int(zy(n))
stp=0		;1 = the move is over

Select curGuy(n)
Case 30		;pig: stampede - runs into them with the head down
	a=10: b=a+26: c=b+14
	If s < a Then
		zani(n)=3:zf(n)=1
		If s Mod 4 = 1 Then makechunk(n,x-s1*10,y+1,2,62)
	EndIf
	If s = a Then juSnd(marioFierceSnd)
	If s => a And s < b Then
		zani(n)=1:zf(n)=((s-a)/2) Mod 4
		If s Mod 5 = 0 Then makechunk(n,x-s1*14,y+1,2,62)
		juHit(n,10,99,smashSnd):juPush(n,6,4,54,8)
		portLine(n,-4,24,6):portLine(n,-4,28,16):portLine(n,-4,24,28)
		If juStep(n,5)=0 And s > a+1 Then zBlowSeq(n)=b
	EndIf
	If s => b Then zani(n)=6:zf(n)=1
	If s => c Then stp=1

Case 31		;alien: acid spray - three drops that come down at three distances
	a=12: b=a+10: c=b+14
	zani(n)=1:zf(n)=2
	If s => a And s < b Then zani(n)=6:zf(n)=1
	If s = a Then
		juSnd(blowSnd)
		For i=0 To 2
			o=juLob(n,8,x+s1*16,y-30,zBlowDir(n),1+i*.9,3.2+i*.3,6,0)
			objHitXspeed(o)=2 : objHitYspeed(o)=2 : objFallTime(o)=34
			objHitChunk(o)=63 : objPic(o,1)=ptPic(56,1) : objPic_(o,1)=ptPic(56,1)
		Next
		makechunk(n,x+s1*18,y-26,zFace(n),63)
	EndIf
	If s => c Then stp=1

Case 32		;foot clan: smoke step - gone, and behind the nearest rival with a flying kick
	a=8: b=a+4: c=b+9: d=c+14
	If s < a Then zani(n)=14:zf(n)=1
	If s = 4 Then makechunk(n,x,y-4,2,26):juSnd(shurikenSnd)
	If s = a Then
		t=juFoe(n,190,100) : tx=0 : g=0
		If t > 0 Then
			sd=1 : If zx(t) < zx(n) Then sd=-1
			tx=Int(zx(t))+sd*26 : g=juGround(tx,zy(t)) : ty=zy(t)
			If g=0 Then sd=-sd:tx=Int(zx(t))+sd*26:g=juGround(tx,zy(t))
		Else
			tx=x+s1*80 : g=juGround(tx,y) : ty=y
			If g=0 Then tx=x+s1*40:g=juGround(tx,y)
		EndIf
		If g > 0 Then
			zoldx(n)=zx(n):zoldy(n)=zy(n)
			zx(n)=tx:zy(n)=ty
			If zy(n) > g-1 Then zy(n)=g-1
			checkZvsWall(n,0)
			juFY(n)=g-1
		EndIf
		If t > 0 Then
			If zx(t) > zx(n) Then zBlowDir(n)=2 Else zBlowDir(n)=4
			zFace(n)=zBlowDir(n)
		EndIf
		makechunk(n,zx(n),zy(n)-8,2,26):juSnd(shurikenSnd)
	EndIf
	If s => a And s < c Then zNoGrav(n)=1
	If s => a And s < b Then zani(n)=8:zf(n)=1
	If s => b And s < c Then
		zani(n)=8:zf(n)=2
		juHit(n,10,99,mikeKickSnd):juPush(n,5,4,52,8)
		portLine(n,0,33,20):portLine(n,0,30,13):portLine(n,0,22,28)
	EndIf
	If s => c Then zani(n)=6:zf(n)=4
	If s => d Then stp=1

Case 33		;shredder: cutting wave - a blade of wind runs over the floor
	a=12: b=a+12: c=b+10
	If s < a Then zani(n)=6:zf(n)=3
	If s = a Then
		juSnd(slashSnd):juSnd(highpunchSnd)
		makechunk(n,x+s1*22,y+4,zFace(n),64)
		o=makeshot(n,61,x+s1*14,y-4,zBlowDir(n))
		If o > 0 Then shotDamage(o)=juDmg(n,9)
	EndIf
	If s => a And s < b Then zani(n)=6:zf(n)=4
	If s => b Then zani(n)=6:zf(n)=1
	If s => c Then stp=1

Case 34		;thug: cartwheel - rolls forward, feet first
	a=6: b=a+30: c=b+10
	If s < a Then zani(n)=3:zf(n)=1
	If s => a And s < b Then
		k=s-a
		zani(n)=5:zf(n)=1+((k/3) Mod 4)
		If k Mod 10 = 0 Then juSnd(blowSnd)
		If k = 20 Then remImune(n)
		If k < 20 Then
			juHit(n,3,10,kickSnd):juPush(n,3,1.5,30,3)
		Else
			juHit(n,6,99,mikeKickSnd):juPush(n,6,5,56,8)
		EndIf
		juLine(n,x,34,6):juLine(n,x,38,16):juLine(n,x,38,28):juLine(n,x,30,38)
		juStep(n,3.5)
	EndIf
	If s => b Then zani(n)=3:zf(n)=1
	If s => c Then stp=1

Case 35		;red horns: fire trap - flames lick out of the floor, then a pillar shoots up there
	a=18: b=a+16: c=b+12
	If s = 2 Then
		t=0 : If juClose(n,210) Then t=juFoe(n,210,60)
		tx=x+s1*70 : ty=juFY(n)
		If t > 0 Then tx=zx(t):ty=zy(t)
		juPX(n,1)=tx : juPY(n,1)=juGround(tx,ty)
		If juPY(n,1)=0 Then juPX(n,1)=x+s1*36:juPY(n,1)=juGround(x+s1*36,juFY(n))
	EndIf
	If s < a Then
		zani(n)=1:zf(n)=(s/3) Mod 2
		If s > 2 And juPY(n,1) > 0 And s Mod 2 = 0 Then makechunk(n,juPX(n,1)+Rand(-12,12),juPY(n,1)-Rand(0,8),2,24)
	Else
		zani(n)=6:zf(n)=1
	EndIf
	If s = a Then
		juSnd(fireHitSnd)
		If juPY(n,1) > 0 Then makechunk(n,juPX(n,1),juPY(n,1)+2,2,65):quake=1:quakeSeq=0
	EndIf
	If s => a And s < b And juPY(n,1) > 0 Then
		juHit(n,11,99,fireHitSnd):juPush(n,1.5,7,60,4):zchunkType(n)=7
		juColumn(n,juPX(n,1),juPY(n,1),36,90)
	EndIf
	If s => c Then stp=1

Case 38		;bowser: flame breath - a stream of fire in front of him
	a=10: b=a+36: c=b+8
	zani(n)=1:zf(n)=0
	If s => a And s < b Then
		k=s-a : l=30+k*5 : If l > 74 Then l=74
		zani(n)=10:zf(n)=1
		If k Mod 12 = 0 Then juSnd(fireHitSnd)
		makechunk(n,x+s1*(30+Rand(0,l-14)),y-22+Rand(-7,7),2,24)
		If k Mod 3 = 0 Then makechunk(n,x+s1*(24+l-Rand(0,16)),y-22+Rand(-9,9),2,24)
		juHit(n,4,10,fireHitSnd):juPush(n,2.5,1,30,2):zchunkType(n)=7
		portLine(n,20,l,12):portLine(n,20,l+6,22):portLine(n,20,l,32)
	EndIf
	If s => c Then stp=1

Case 39		;thief: covering fire - jumps back and shoots three times on the way
	a=5: b=a+20: c=b+14
	zani(n)=6:zf(n)=3
	If s < a Then zani(n)=6:zf(n)=1
	If s = a Then juSnd(blowSnd):makechunk(n,x+s1*8,y+1,2,62)
	If s => a And s < b Then
		k=s-a
		zNoGrav(n)=1
		If k < 10 Then movey(n,-2.5) Else movey(n,2.5)
		zBlowDir(n)=6-zBlowDir(n):juStep(n,3):zBlowDir(n)=6-zBlowDir(n)
		If k Mod 7 < 4 And k > 1 Then zf(n)=4
		If k Mod 7 = 2 Then juBullet(n,10,4,3):juSnd(gotShotSnd)
	EndIf
	If s => c Then stp=1

Case 40		;turtle: shell dash - slides over the floor, comes back once from a wall
	a=9: b=a+36: c=b+10
	zani(n)=6:zf(n)=1 : If s > 4 Then zf(n)=2
	If s = a Then juSnd(blowSnd)
	If s => a And s < b Then
		zf(n)=3+((s/2) Mod 3)
		If s Mod 4 = 0 Then makechunk(n,x-s1*10,y-2,2,28)
		juHit(n,8,24,tucupSnd):juPush(n,3,4,44,4)
		juLine(n,x,24,3):juLine(n,x,26,9):juLine(n,x,20,15)
		If juStep(n,6.5)=0 And s > a+1 Then
			If juN(n)=0 Then
				juN(n)=1:juTurn(n):remImune(n):juSnd(tucupSnd)
				makechunk(n,x+s1*8,y-6,2,1)
			Else
				zBlowSeq(n)=b
			EndIf
		EndIf
	EndIf
	If s => b Then zf(n)=2 : If s > b+4 Then zf(n)=1
	If s => c Then stp=1

Case 42		;joker: laughing gas - a cloud that stays in front of him for a while
	a=12: b=a+42: c=b+8
	zani(n)=10:zf(n)=6 : If s > 5 Then zf(n)=7
	If s = a Then
		juSnd(jokerSnd)
		juPX(n,1)=x+s1*46 : juPY(n,1)=y
		makechunk(n,x+s1*46,y-10,2,26)
	EndIf
	If s => a Then zani(n)=6:zf(n)=1 : If (s/4) Mod 2 = 1 Then zf(n)=6
	If s => a And s < b Then
		tx=juPX(n,1) : ty=juPY(n,1)
		If s Mod 3 = 0 Then makechunk(n,tx+Rand(-34,34),ty-Rand(2,44),2,63)
		If s Mod 4 = 0 Then makechunk(n,tx+Rand(-34,34),ty-Rand(2,44),2,28)
		juHit(n,3,12,rashHitSnd):juPush(n,.7,1.5,26,3):zchunkType(n)=63
		For i=0 To 4
			juLine(n,tx,76-i*6,y-ty+5+i*10)
		Next
	EndIf
	If s => c Then stp=1

Case 44		;venom: creeping spikes - three dark spikes run away from him over the floor
	a=12: b=a+30: c=b+10
	zani(n)=15:zf(n)=5
	If s => a And s < b Then
		k=s-a
		zf(n)=4
		If k Mod 6 = 0 And k < 18 Then
			juN(n)=juSpike(n,juN(n),x+s1*(42+k*6),juFY(n))
			juSnd(slashSnd)
			If k = 0 Then quake=1:quakeSeq=0
		EndIf
		If k > 2 And k < 26 Then juSpikeHit(n,10,2,6)
	EndIf
	If s => c Then stp=1

Default
	stp=1
End Select

If stp=1 Then zBlowSeq(n)=0:zBlow(n)=0:zBlowSeq2(n)=0
End Function

;from how far the CPU uses it
Function enemyDownReach(n)
k=110
Select curGuy(n)
	Case 31:k=95
	Case 32,33,35:k=170
	Case 34:k=80
	Case 38:k=85
	Case 39:k=200
	Case 42:k=80
End Select
zBlowDist(n,9)=k : dangerMove9(n)=0
End Function

;----------- throw ----------------------------------------------------------------------------------
; THROW next to a rival: catches him, does something with him and slams or throws him. Before, these
; ten gave a normal attack. Slots 1-4 only; venom (moves2.bb) and gray ninja have their own already.
; zBlowSeq2: 0 = reaches out, 1 = holds somebody, 2 = afterwards
Function enemyThrow(n)
zFace(n)=zBlowDir(n)
zBlowEffect(n)=0 : zBlowStill(n)=0
zBlowSeq(n)=zBlowSeq(n)+1
s=zBlowSeq(n) : g=curGuy(n) : s1=juSide(n)
zNoMove(n)=1:zNoJump(n)=1:zjump(n)=0:zjump2(n)=0
If s = 1 Then zBlowSeq2(n)=0:zGrabs(n)=0:zGrabsThis(n)=0

If zBlowSeq2(n)=0 Then
	thPic(n,g,-1)
	If s = 6 Then juSnd(blowSnd)
	If s => 6 And s < 10 Then
		grabbing(n,zx(n),zy(n)-6,zGrabDist(n)+9,11)
		If zGrabs(n)=1 Then zBlowSeq2(n)=1:zBlowSeq(n)=100:juN(n)=0:juFY(n)=zy(n):juSnd(ddHitSnd)
	EndIf
	If s > 24 Then zBlowSeq(n)=0:zBlow(n)=0
	If zBlowSeq2(n)=0 Then Return
EndIf

If zBlowSeq2(n)=1 Then
	en=zGrabsThis(n) : k=zBlowSeq(n)-100
	If en > 0 Then
		If zon(en)=0 Then en=0
	EndIf
	If en=0 Then
		zBlowSeq2(n)=2:zBlowSeq(n)=200
	Else
		zShield(n)=1
		thPic(n,g,k)
		If thHold(n,g,en,k) Then
			thLetGo(n,g,en)
			zBlowSeq2(n)=2:zBlowSeq(n)=200
		EndIf
	EndIf
	Return
EndIf

thPic(n,g,900)
If s > 216 Then zBlowSeq(n)=0:zBlow(n)=0:zBlowSeq2(n)=0
End Function

;own picture: k = -1 reaches out, 0.. holds somebody, 900 = afterwards
Function thPic(n,g,k)
z1=6 : z2=1
Select g
	Case 30
		If k > 7 And k < 900 Then z1=4
		If k = 900 Then z1=3
	Case 31
		If k => 0 And k Mod 10 < 5 Then z1=1:z2=2
		If k = 900 Then z1=6:z2=3
	Case 32
		If k > 5 Then z1=3
		If k > 17 And k < 900 Then z1=14:z2=1
	Case 33
		z1=10:z2=2
		If k > 7 Then z2=5
		If k = 900 Then z2=3
	Case 34
		If k => 0 Then
			z2=4
			If k Mod 10 > 4 Then z1=9:z2=1
			If k = 900 Then z1=6:z2=3
		EndIf
	Case 38
		z1=1:z2=0
		If k > 7 And k < 22 Then z1=4:z2=1
	Case 39
		z2=3
		If k > 7 And k < 20 And k Mod 6 < 4 Then z2=4
		If k => 20 And k < 900 Then z2=2
	Case 40
		If k => 0 And k < 900 Then z2=3+((k/3) Mod 3)
		If k = 900 Then z2=2
	Case 42
		If k => 0 Then z1=10:z2=6
		If k > 9 Then z2=7
		If k = 900 Then z1=6:z2=1+((zBlowSeq(n)/4) Mod 2)*5
End Select
zani(n)=z1:zf(n)=z2
End Function

;what he does with the rival he holds: gx in front, gy above the feet, ga = falling picture of the
;rival. Returns 1 when he lets go.
Function thHold(n,g,en,k)
s1=juSide(n)
gx=18 : gy=3 : ga=1 : tt=26
Select g
	Case 30			;pig: jumps up with him and lands on top of him
		tt=99
		If k > 7 Then
			gx=8 : gy=-4 : ga=6 : zNoGrav(n)=1
			If k < 17 Then movey(n,-5) Else movey(n,6)
			If k = 8 Then juSnd(marioFierceSnd)
			If k > 18 And (zongnd(n)=1 Or k > 60) Then tt=k
		EndIf
	Case 31			;alien: bites three times
		tt=30 : gx=26 : gy=6
		If k Mod 10 = 5 Then juSnd(rashHitSnd):makechunk(n,zx(n)+s1*24,zy(n)-28,zFace(n),63)
		If k Mod 10 > 4 Then ga=5
	Case 32			;foot clan: over the shoulder, down on the floor behind him
		tt=24
		If k > 5 Then gx=10:gy=26:ga=5
		If k > 11 Then gx=-8:gy=42:ga=6
		If k > 17 Then gx=-26:gy=24:ga=6
	Case 33			;shredder: lifts him with the claws, cuts, throws
		tt=26
		If k > 7 Then gx=12:gy=42:ga=5
		If k = 8 Or k = 15 Or k = 21 Then juSnd(slashSnd):makechunk(n,zx(n)+s1*18,zy(n)-26,zFace(n),64)
	Case 34			;thug: three knees, then the fist
		tt=30 : gx=17
		If k Mod 10 > 4 Then gy=9:ga=5
		If k Mod 10 = 5 Then juSnd(kickSnd):makechunk(n,zx(n)+s1*16,zy(n)-26,zFace(n),1)
	Case 35			;red horns: sets him on fire
		tt=26 : gx=20 : gy=4+k/2
		If (k/4) Mod 2 = 1 Then ga=5
		If k Mod 10 = 0 Then juSnd(fireHitSnd)
		makechunk(n,zx(n)+s1*gx+Rand(-9,9),zy(n)-gy-Rand(0,34),2,24)
	Case 38			;bowser: up with him and down on the floor
		tt=28 : gx=36
		If k > 7 Then gx=30:gy=44:ga=5
		If k > 21 Then gx=42:gy=26:ga=6
		If k = 8 Then juSnd(marioFierceSnd)
	Case 39			;thief: two shots from close up, then a hard landing
		tt=28 : gx=26
		If k = 8 Or k = 14 Then juSnd(gotShotSnd):makechunk(n,zx(n)+s1*27,zy(n)-38,zBlowDir(n),50)
		If k > 7 Then ga=5
		If k => 20 Then gx=8:gy=36:ga=6
	Case 40			;turtle: the rival is whirled around on the spinning shell
		tt=28 : ga=5 : gy=16
		Select (k/3) Mod 4
			Case 0:gx=14
			Case 1:gx=0:ga=6
			Case 2:gx=-14
			Case 3:gx=0:ga=1
		End Select
		If k Mod 7 = 0 Then juSnd(tucupSnd)
	Case 42			;joker: hands him a bomb
		tt=28 : gx=22
		If k = 10 Then juSnd(jokerSnd)
		If k > 9 And k Mod 3 = 0 Then makechunk(n,zx(n)+s1*18,zy(n)-24,2,1)
End Select
zoldx(en)=zx(n):zoldy(en)=zy(n)
zx(en)=zx(n)+gx*s1 : zy(en)=zy(n)-gy
zGrabbed(en)=1:zGrabbedBy(en)=n
zHit(en)=1:zHitSeq(en)=0:zFallTime(en)=40:zHitHold(en)=0
zFace(en)=6-zBlowDir(n)
zani(en)=2:zf(en)=ga
checkZvsWall(en,1)
If k => tt Then Return 1
Return 0
End Function

;slams or throws him: damage, place, speed
Function thLetGo(n,g,en)
s1=juSide(n)
d=12 : gx=26 : gy=16 : h#=6 : v#=4 : t=56 : slam=0
Select g
	Case 30:d=14:gx=8:slam=1
	Case 31:d=12:h=5:v=5
	Case 32:d=12:gx=-32:slam=1
	Case 33:d=14:gy=24:h=7:v=3:juSnd(slashSnd):makechunk(n,zx(n)+s1*24,zy(n)-20,zFace(n),64)
	Case 34:d=14:h=8:v=4:juSnd(mikePunchSnd)
	Case 35:d=13:h=2:v=8:t=64:juSnd(fireHitSnd)
	Case 38:d=16:gx=44:slam=1
	Case 39:d=13:gx=32:slam=1
	Case 40:d=11:h=6:v=6
	Case 42:d=15:h=7:v=6:t=60:juSnd(explodeSnd)
End Select
If slam=1 Then gy=0
If zongnd(n)=0 And juGround(Int(zx(n)),Int(zy(n)))=0 Then slam=0	;nothing to slam him on
zoldx(en)=zx(n):zoldy(en)=zy(n)
zx(en)=zx(n)+gx*s1 : zy(en)=zy(n)-gy
checkZvsWall(en,1)
x=Int(zx(en)) : y=Int(zy(en))
zHitModeTaken(en)=2:zHit(en)=1:zBouncedGnd(en)=0
zFace(en)=6-zBlowDir(n):zFallDir(en)=zBlowDir(n)
If gx < 0 Then zFallDir(en)=6-zBlowDir(n):zFace(en)=zBlowDir(n)
If slam=1 Then
	zHitSeq(en)=16:zHitHold(en)=26		;16 = lies on the floor
	zFallSpeed(en)=3:zUpFallSpeed(en)=5:zFallTime(en)=60
	zani(en)=2:zf(en)=0
	quake=1:quakeSeq=0
	juSnd(smashSnd)
	makechunk(n,x-12,y+1,2,62):makechunk(n,x+12,y+1,2,62):makechunk(n,x,y-4,2,5)
Else
	zHitSeq(en)=0:zHitHold(en)=0
	zFallSpeed(en)=h:zUpFallSpeed(en)=v:zFallTime(en)=t
	zani(en)=2:zf(en)=5
	juSnd(throwsnd)
EndIf
If g=35 Then
	q=juGround(x,Int(zy(n))) : If q > 0 Then makechunk(n,x,q+2,2,65)
EndIf
If g=42 Then makechunk(n,x-8,y-14,2,26):makechunk(n,x+8,y-20,2,26):makechunk(n,x,y-16,2,30):quake=1:quakeSeq=0
d=juDmg(n,d)
zDamage(en)=zDamage(en)+d : zLife(en)=zLife(en)-d
zGrabs(n)=0:zGrabsThis(n)=0:zGrabbed(en)=0:zGrabbedBy(en)=0
End Function

;hits everybody he reaches at once (the engine finds one fighter per picture)
Function jutsuAll(n)
If curGuy(n) < 11 Then Return 0
If zCurBlow(n)=14 Then Return 1
If zCurBlow(n)=5 And n < 5 And curGuy(n) <> 51 Then Return 1
If zCurBlow(n)=9 And n < 5 And curGuy(n) <> 51 And curGuy(n) <> 11 Then Return 1
Return 0
End Function

;A hit stops the attacker for a moment. With a crowd around him one stop followed the other and the
;move never ended: after four of them the fighters of this port just go on.
Function jutsuPause(n)
If curGuy(n) < 11 Then Return
If zBlowSeq(n) < juPauseSeq(n) Then juPauses(n)=0	;a new move
juPauseSeq(n)=zBlowSeq(n)
juPauses(n)=juPauses(n)+1
If juPauses(n) > 4 Then zBlowStill(n)=0
End Function

;----------- pictures, names and reach -------------------------------------------------------------
;big picture for the start of the move: no such picture is shipped for the enemies
Function jutsuPic(g,side)	;side 4 = mirrored
z1=6 : z2=1
Select g
	Case 32:z1=8:z2=2
	Case 33:z1=10:z2=4
	Case 34:z1=8
	Case 35:z1=1:z2=0
	Case 38:z1=10
	Case 39:z2=4
	Case 40:z1=1:z2=0
	Case 42:z1=10:z2=8
	Case 44:z1=14:z2=3
End Select
If side=4 Then Return PortBigImage(zpic_(g,z1,z2),250,136)
Return PortBigImage(zpic(g,z1,z2),250,136)
End Function

Function jutsuName$(g)
Select g
	Case 11: Return "whirlwind"
	Case 30: Return "boulder roll"
	Case 31: Return "acid rain"
	Case 32: Return "smoke ambush"
	Case 33: Return "steel tempest"
	Case 34: Return "street fury"
	Case 35: Return "inferno pillars"
	Case 38: Return "lava quake"
	Case 39: Return "lead storm"
	Case 40: Return "shell ricochet"
	Case 42: Return "bomb carnival"
	Case 44: Return "black eruption"
	Case 51: Return "thunder blade"
End Select
Return ""
End Function

;name of the move next to the picture
Function jutsuTitle(n)
t$=jutsuName$(curGuy(n))
If t$ = "" Then Return
x=priW(t$)+140 : If zSuperDir(n)=4 Then x=priW(t$)-140
q=zSuperMoveSeq(n)
If q < 10 Then
	If zSuperDir(n)=4 Then x=x-(10-q)*30 Else x=x+(10-q)*30
EndIf
old=fontType : fontType=1
w=640-2*priW(t$)		;the letters are dark: gold plate behind them
Color 120,70,0 : Rect x-14,zSuperY(n)+39,w+34,40,1
Color 255,176,32 : Rect x-12,zSuperY(n)+41,w+30,36,1
Color 255,222,120 : Rect x-12,zSuperY(n)+41,w+30,10,1
pri x,zSuperY(n)+50,t$
fontType=old
End Function

;enemies that fight with bullets, fire, acid or bombs fill the super bar with those hits too (the engine
;only counts blows: thief and red horns could never fill it). Things thrown by a jutsu do not count.
Function jutsuGain(o,d)
If o < 1 Or o > 30 Then Return
If portIsEnemy(curGuy(o))=0 Then Return
If curGuy(o)=35 Or curGuy(o)=39 Then d=d*2
zSuperBar(o)=zSuperBar(o)+d : If zSuperBar(o) > 100 Then zSuperBar(o)=100
End Function

;from how far the CPU uses it (enemies with a full bar: in practice the bosses)
Function jutsuReach(n)
Select curGuy(n)
	Case 30:zBlowDist(n,14)=160
	Case 31:zBlowDist(n,14)=150
	Case 32:zBlowDist(n,14)=220
	Case 33:zBlowDist(n,14)=130
	Case 34:zBlowDist(n,14)=70
	Case 35:zBlowDist(n,14)=200
	Case 38:zBlowDist(n,14)=180
	Case 39:zBlowDist(n,14)=300
	Case 40:zBlowDist(n,14)=180
	Case 42:zBlowDist(n,14)=200
	Case 44:zBlowDist(n,14)=220
	Case 51:zBlowDist(n,14)=240
End Select
End Function
