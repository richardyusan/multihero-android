;=============================================================================
; bayu.bb - BAYU, the original fighter of this port (character 11)
;
; A pencak silat fighter who hits with the wind. Sprites: tools/mkbayu.py -> port_assets/gfx/11.
;   attack            palm, attack again = second palm      up + attack       high kick
;   down + attack     sweep                                 jump + attack     flying kick
;   special           wind disc                             down + special    gust dash
;   up + special      rising whirl                          throw             lift and throw
;   jutsu             whirlwind that pulls in and hits everybody around him
;=============================================================================
Function DoBayu(n)

;block, throw item, dodge, club, gun and pick up work like the other ninja (same frame numbers)
Select zCurBlow(n)
	Case 0,6,8,11,12,13
		DoGaiden(n)
		Return
End Select

zFace(n)=zBlowDir(n)
zBlowEffect(n)=0

	If zCurBlow(n)=14 Then zBlowStill(n)=0	;the jutsu runs on, no matter how many are caught in it
	If zBlowStill(n)=1 Then
		zBlowStillSeq(n)=zBlowStillSeq(n)+1
		If zBlowStillSeq(n) > zBlowStillTime(n) Then zBlowStill(n)=0
		Goto noBlowSeq11
	EndIf

zBlowSeq(n)=zBlowSeq(n)+1
fresh=1		;0 = the move stands still after a hit: this picture was already worked on
.noBlowSeq11
zchunkType(n)=20

Select zCurBlow(n)

Case 1	;palm, second palm when attack is pressed again
	a=7: b=a+7: c=b+5: d=c+8: e=d+7
	zNoMove(n)=1: zNoJump(n)=1
	If zBlowSeq(n) = 1 Then zBlowSeq2(n)=0
	If zBlowSeq(n) > 3 And shotKey(n)=1 Then zBlowSeq2(n)=1
	If zBlowSeq(n) => 1 And zBlowSeq(n) < a Then zani(n)=6:zf(n)=1
	If zBlowSeq(n) = a And gameSound Then PlaySound blowsnd
	If zBlowSeq(n) => a And zBlowSeq(n) < b Then
		zani(n)=6:zf(n)=2
		portHit(n,6,40,8,mikePunchSnd):portLine(n,0,28,21):portLine(n,0,30,29):portLine(n,0,28,35)
	EndIf
	If zBlowSeq(n) => b And zBlowSeq(n) < c Then
		zani(n)=6:zf(n)=1
		If zBlowSeq2(n)=0 And zBlowSeq(n) = c-1 Then zBlowSeq(n)=e
	EndIf
	If zBlowSeq(n) = c And zBlowStill(n)=0 Then
		remImune(n)
		If gameSound Then PlaySound blowsnd
	EndIf
	If zBlowSeq(n) => c And zBlowSeq(n) < d Then
		zani(n)=6:zf(n)=3:movex2(n,zBlowDir(n),1)
		portHit(n,9,40,10,highpunchsnd):portLine(n,0,28,17):portLine(n,0,31,26):portLine(n,0,28,35)
	EndIf
	If zBlowSeq(n) => d And zBlowSeq(n) < e Then zani(n)=6:zf(n)=1
	If zBlowSeq(n) => e Then zBlowSeq(n)=0:zBlow(n)=0

Case 2	;flying kick
	a=6: b=34
	zNoJump(n)=0: zJumping(n)=1
	If zBlowSeq(n) => 1 And zBlowSeq(n) =< a Then zani(n)=8:zf(n)=1:zblowAlert(n)=1
	If zBlowSeq(n) = a And gameSound Then PlaySound blowsnd
	If zBlowSeq(n) > a And zBlowSeq(n) =< b Then
		zani(n)=8:zf(n)=2
		portHit(n,9,99,12,kicksnd):portLine(n,0,24,11):portLine(n,0,25,17):portLine(n,0,22,23)
	EndIf
	If zBlowSeq(n) > b Then zBlowSeq(n)=0:zBlow(n)=0:zBlowStill(n)=0
	If zongnd(n)=1 And zBlowStill(n)=0 And zBlowSeq(n) > 2 Then zBlow(n)=0:zblowseq(n)=0

Case 4	;sweep
	a=6: b=a+9: c=b+7
	zNoMove(n)=1: zNoJump(n)=1
	zheight(n)=zduckHeight(n)
	If zBlowSeq(n) => 1 And zBlowSeq(n) < a Then zani(n)=9:zf(n)=1
	If zBlowSeq(n) = a And gameSound Then PlaySound blowsnd
	If zBlowSeq(n) => a And zBlowSeq(n) < b Then
		zani(n)=9:zf(n)=2
		portHit(n,8,99,10,kicksnd):portLine(n,0,24,3):portLine(n,0,26,8):portLine(n,0,24,13)
	EndIf
	If zBlowSeq(n) => b And zBlowSeq(n) < c Then zani(n)=9:zf(n)=3
	If zBlowSeq(n) => c Then zBlowSeq(n)=0:zBlow(n)=0:zduck(n)=1

Case 5	;rising whirl
	a=4: b=a+28: k=zBlowSeq(n)-a
	zNoJump(n)=1: zJumping(n)=0
	ztopspeed(n)=1
	If zBlowSeq(n) => 1 And zBlowSeq(n) < a Then zani(n)=14:zf(n)=1:zNoMove(n)=1
	If zBlowSeq(n) = a Then
		zjump(n)=0
		If gameSound Then PlaySound shurikenSnd
	EndIf
	If zBlowSeq(n) => a And zBlowSeq(n) < b Then
		zNoGrav(n)=1:zantiplat(n)=1:movey(n,-3.5)
		zani(n)=7:zf(n)=1+((k/3) Mod 4)
		zblowback(n)=1
		portHit(n,2,8,3,slashSnd)
		portLine(n,-20,40,9):portLine(n,-22,44,21):portLine(n,-20,40,33):portLine(n,-13,26,45)
		zHitMode(n)=2:zHitSpeed#(n)=1:zHitUpSpeed#(n)=3:zHitTime(n)=40:zBlowHold(n)=4
		If zHitHead(n)=1 Then zBlowSeq(n)=b
	EndIf
	If zBlowSeq(n) => b Then
		zani(n)=4:zf(n)=1
		If zongnd(n)=1 Or zBlowSeq(n) > b+90 Then zBlowSeq(n)=0:zBlow(n)=0:zBlowStill(n)=0
	EndIf

Case 7	;wind disc
	a=9: b=a+22
	zNoMove(n)=1: zNoJump(n)=1: zjump(n)=0
	If zBlowSeq(n) => 1 And zBlowSeq(n) =< a Then zani(n)=10:zf(n)=1
	If zBlowSeq(n) > a Then zani(n)=10:zf(n)=2
	If zBlowSeq(n) = a Then
		If gameSound Then PlaySound shurikenSnd
		If zFace(n)=2 Then x=zx(n)+22 Else x=zx(n)-22
		makeshot(n,60,x,zy(n)-20,zFace(n))
	EndIf
	If zBlowSeq(n) > b Then zBlowSeq(n)=0:zBlow(n)=0

Case 9	;gust dash
	a=7: b=a+15: c=b+9
	zNoJump(n)=1: zNoMove(n)=1
	If zBlowSeq(n) => 1 And zBlowSeq(n) < a Then zani(n)=12:zf(n)=1
	If zBlowSeq(n) = a Then
		zjump(n)=0
		If gameSound Then PlaySound swordSnd
	EndIf
	If zBlowSeq(n) => a And zBlowSeq(n) < b Then
		zani(n)=12:zf(n)=2:zNoGrav(n)=1:movex2(n,zBlowDir(n),6)
		portHit(n,11,99,10,highpunchsnd):portLine(n,0,33,14):portLine(n,0,35,22):portLine(n,0,33,30)
		zHitMode(n)=2:zHitSpeed#(n)=5:zHitUpSpeed#(n)=2:zHitTime(n)=45
		If rendert=1 Then makeChunk(n,zx(n),zy(n)-12,2,13)
	EndIf
	If zBlowSeq(n) => b And zBlowSeq(n) < c Then zani(n)=12:zf(n)=1
	If zBlowSeq(n) => c Then zBlowSeq(n)=0:zBlow(n)=0

Case 10	;high kick
	a=6: b=a+10: c=b+7
	zNoMove(n)=1: zNoJump(n)=1
	If zBlowSeq(n) => 1 And zBlowSeq(n) < a Then zani(n)=14:zf(n)=1
	If zBlowSeq(n) = a And gameSound Then PlaySound blowsnd
	If zBlowSeq(n) => a And zBlowSeq(n) < b Then
		zani(n)=14:zf(n)=2
		portHit(n,9,99,10,mikeKickSnd):portLine(n,0,18,24):portLine(n,0,18,32):portLine(n,0,19,40):portLine(n,0,17,48):portLine(n,0,13,54)
	EndIf
	If zBlowSeq(n) => b And zBlowSeq(n) < c Then zani(n)=14:zf(n)=1
	If zBlowSeq(n) => c Then zBlowSeq(n)=0:zBlow(n)=0

Case 14	;whirlwind (jutsu)
	a=12: b=a+72: c=b+10: k=zBlowSeq(n)-a
	zNoMove(n)=1: zNoJump(n)=1: zjump(n)=0
	If zBlowSeq(n) = 1 Then zSuperMove(n)=1:zSuperMoveSeq(n)=0
	If zBlowSeq(n) => 1 And zBlowSeq(n) < a Then zani(n)=14:zf(n)=1
	If zBlowSeq(n) => a And zBlowSeq(n) < b Then
		zBlowStill(n)=0
		zani(n)=12:zf(n)=3+((k/3) Mod 4)
		zNoGrav(n)=1:zShield(n)=1:zblowback(n)=1
		If k Mod 18 = 0 And gameSound Then PlaySound shurikenSnd
		If k Mod 6 = 0 Then quake=1:quakeSeq=0
		;the wind pulls everybody near towards the middle
		For nn=1 To zzamount
			If nn <> n And zon(nn)=1 And zStone(nn)=0 And zShield(nn)=0 And (teamAttack=1 Or zteam(nn) <> zteam(n)) Then
				If Abs(zx(nn)-zx(n)) < 130 And Abs(zx(nn)-zx(n)) > 8 And Abs(zy(nn)-zy(n)) < 90 Then
					zoldx(nn)=zx(nn)
					If zx(nn) > zx(n) Then zx(nn)=zx(nn)-1.5 Else zx(nn)=zx(nn)+1.5
					checkZvsWall(nn,1)
				EndIf
			EndIf
		Next
		portHit(n,3,12,0,slashSnd)
		portLine(n,-14,28,6):portLine(n,-22,44,22):portLine(n,-28,56,40):portLine(n,-36,72,60):portLine(n,-40,80,78)
		zHitMode(n)=2:zHitSpeed#(n)=1:zHitUpSpeed#(n)=2:zHitTime(n)=40:zBlowHold(n)=4
		If zBlowSeq(n) => b-8 Then
			zBlowDamage(n)=10:zHitSpeed#(n)=7:zHitUpSpeed#(n)=4:zHitTime(n)=60
			zBlowImpact(n)=99
			If zBlowSeq(n) = b-8 And fresh=1 Then remImune(n)
		EndIf
	EndIf
	If zBlowSeq(n) => b And zBlowSeq(n) < c Then zani(n)=4:zf(n)=1
	If zBlowSeq(n) => c Then zBlowSeq(n)=0:zBlow(n)=0:zSuperBar(n)=0

Case 15	;grab, lift, throw
	a=7: b=a+8: c=b+16: d=c+14
	zNoMove(n)=1: zNoJump(n)=1
	If zBlowSeq(n) = 1 Then zGrabs(n)=0:zGrabsThis(n)=0
	If zFace(n)=2 Then dir=4:dir2=2:s1=1 Else dir=2:dir2=4:s1=-1
	If zBlowSeq(n) => 1 And zBlowSeq(n) < b Then zani(n)=15:zf(n)=1
	If zBlowSeq(n) = a Then
		If gameSound Then PlaySound blowsnd
		grabbing(n,zx(n),zy(n)-3,zGrabDist(n)+3,6)
		If zGrabs(n)=1 Then zBlowSeq(n)=b
	EndIf
	If zBlowSeq(n) = b-1 Then zBlowSeq(n)=d
	en=zGrabsThis(n)
	If zBlowSeq(n) => b And zBlowSeq(n) < c Then
		If en=0 Or zon(en)=0 Then
			zBlowSeq(n)=d
		Else
			zani(n)=15:zf(n)=2
			zoldx(en)=zx(n)
			zx(en)=zx(n)+3*s1 : zy(en)=zy(n)-43
			zGrabbed(en)=1:zGrabbedBy(en)=n
			zHit(en)=1:zHitSeq(en)=0:zFallTime(en)=40
			zFace(en)=dir:zani(en)=2:zf(en)=4
		EndIf
	EndIf
	If zBlowSeq(n) = c And en > 0 Then
		zoldx(en)=zx(n)
		zx(en)=zx(n)+22*s1 : zy(en)=zy(n)-24
		checkZvsWall(en,1)
		zHitModeTaken(en)=2:zHit(en)=1:zHitSeq(en)=0:zBouncedGnd(en)=0
		zFallSpeed(en)=7:zUpFallSpeed(en)=4:zFallTime(en)=55:zHitHold(en)=0
		zFace(en)=dir:zFallDir(en)=dir2
		zDamage(en)=zDamage(en)+10 : zLife(en)=zLife(en)-10
		zGrabs(n)=0:zGrabsThis(n)=0:zGrabbed(en)=0:zGrabbedBy(en)=0
		If gameSound Then PlaySound throwsnd
	EndIf
	If zBlowSeq(n) => c And zBlowSeq(n) < d Then zani(n)=15:zf(n)=3
	If zBlowSeq(n) => d Then zBlowSeq(n)=0:zBlow(n)=0

Default
	zBlowSeq(n)=0:zBlow(n)=0
End Select

End Function
