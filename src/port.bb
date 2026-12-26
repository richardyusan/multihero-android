;=============================================================================
; port.bb - input helpers added by the Android port
;
; Touch controls and game pads give their buttons to the game directly as actions of a player
; (PortActDown / PortActHit, runtime/bbrt.cpp), not as keyboard keys. So they keep working when the
; keys are remapped in Options > Controls (even badly), and every pad controls its own player:
; the first pad used is player 1, the second player 2, and so on.
;
; Action numbers: 0 up, 1 down, 2 left, 3 right, 4 attack, 5 special, 6 jump, 7 block, 8 throw
;=============================================================================

;adds touch / pad actions of player n to the keys read from the keyboard (called in Getinput)
Function portActions(n)
If PortActDown(n,0) Then upKey(n)=1:hitKey(n)=1
If PortActDown(n,1) Then downKey(n)=1:hitKey(n)=1
If PortActDown(n,2) Then leftKey(n)=1:hitKey(n)=1
If PortActDown(n,3) Then rightKey(n)=1:hitKey(n)=1
If PortActHit(n,2) Then leftKeyhit(n)=1:hitKey(n)=1
If PortActHit(n,3) Then rightKeyhit(n)=1:hitKey(n)=1
If PortActHit(n,5) Then specialkey(n)=1:hitKey(n)=1
If PortActHit(n,4) Then shotKey(n)=1:hitKey(n)=1
If PortActHit(n,6) Then jumpKey(n)=1:hitKey(n)=1
If PortActDown(n,6) Then jumpKeyDown(n)=1:hitKey(n)=1
If PortActHit(n,8) Then grabKey(n)=1:hitKey(n)=1
If PortActDown(n,7) Then blockKey(n)=1:hitKey(n)=1
If shotkey(n)=1 And blockkey(n)=1 Then grabKey(n)=1
If blockKey(n)=1 And specialKey(n)=1 Then superKey(n)=1
End Function

;menus: players 2-4 move their pointer with their pad (player 1 uses the touch / mouse pointer)
Function portPointerActions(n)
If PortActDown(n,0) Then upKey(n)=1
If PortActDown(n,1) Then downKey(n)=1
If PortActDown(n,2) Then leftKey(n)=1
If PortActDown(n,3) Then rightKey(n)=1
If PortActHit(n,4) Then shotKey(n)=1
End Function

;any attack / special press of any player ("press any key" screens)
Function portAnyPress()
r=0
For n=1 To 4
	If PortActHit(n,4) Or PortActHit(n,5) Then r=1
Next
Return r
End Function

;once per frame of a match: tells the touch overlay a match runs, applies the adventure cheats
;chosen on the main menu (infinite health / infinite jutsu, never in VS or online)
Function portFrame()
PortScreen(3)
If vsMode=0 Then
	For n=1 To zzamount
		If zon(n)=1 And zAI(n)=0 Then
			If PortCheat(1) Then zlife(n)=100
			If PortCheat(2) Then zSuperBar(n)=100
		EndIf
	Next
EndIf
End Function

;----------- main menu > CHEATS (menuOption = 7) ---------------------------------
; The same switches as the touch buttons on the main menu, as menu items that the mouse
; (PC, web), the touch screen and the pads can click. Saved by the runtime (port_cheats.cfg).
Function cheatsMenu()
pointers
PortScreen(1)

For n=1 To buttonAmount
If clickedBut(n) Then
	Select n
	Case 1: PortSetCheat(1, 1-PortCheat(1))
	Case 2: PortSetCheat(2, 1-PortCheat(2))
	Case 3
		If cheat(1)=0 Then
			cheatUnlockAll()
			warning=1 : warnSeq=0 : strWarning$="all characters and maps unlocked!"
		Else
			warning=1 : warnSeq=0 : strWarning$="already unlocked"
		EndIf
	Case 4: PortSetCheat(3, 1-PortCheat(3))
	Case 5: menuOption=2
	End Select
	If gamesound Then PlaySound ddhitsnd
EndIf
Next

buttonAmount = 5
For b=1 To 5
	xBut(b)=110 : yBut(b)=196+(b-1)*36 : wBut(b)=420 : hBut(b)=24
Next
yBut(5)=yBut(5)+44

butText$(1)="infinite health: "+portOnOff$(PortCheat(1))
butText$(2)="infinite jutsu: "+portOnOff$(PortCheat(2))
butText$(3)="unlock all chars + maps: "+portOnOff$(cheat(1))
butText$(4)="enemy fighters: "+portOnOff$(PortCheat(3))
butText$(5)=strInfo$(48)	;back

fontType=1
pri priW("cheats"),155,"cheats"
For b=1 To 5
	If b < 5 Then
		If (b=3 And cheat(1)=1) Or (b < 3 And PortCheat(b)=1) Or (b=4 And PortCheat(3)=1) Then Color 40,140,70 Else Color 60,62,80
		Rect 104,yBut(b)-3,432,26,1
	EndIf
	pri priW(butText$(b)),yBut(b),butText$(b)
Next
Color 200,200,215
t$="health and jutsu work in adventure mode only"
Text 320-Len(t$)*4,336,t$
t$="enemy fighters: play as the enemies in adventure, versus and online"
Text 320-Len(t$)*4,354,t$

For n=1 To 4
	DrawImage pointerPic(n),xpointer(n),ypointer(n)
Next
End Function

Function portOnOff$(v)
If v Then Return "on"
Return "off"
End Function

;----------- fighters of the character select screen ------------------------------
; Slots 1-11 are the fighters, the slots after them the enemies (Options or CHEATS > enemy
; fighters). Bosses that cannot walk, helpers and machines are left out.
Dim portEnemy(20), portPic(60)
Global portEnemyCount

Function portRosterInit()
portEnemy(1)=30 : portEnemy(2)=31 : portEnemy(3)=32 : portEnemy(4)=33 : portEnemy(5)=34 : portEnemy(6)=35
portEnemy(7)=38 : portEnemy(8)=39 : portEnemy(9)=40 : portEnemy(10)=42 : portEnemy(11)=44 : portEnemy(12)=51
portEnemyCount=12
For i=1 To portEnemyCount
	g=portEnemy(i)
	butPic2(g)=LoadImage("gfx\"+g+"\zwalk0.bmp")
	If FileType("gfx\"+g+"\zIcon.bmp")=1 Then
		zIcon(g)=LoadImage("gfx\"+g+"\zIcon.bmp")
	Else
		zIcon(g)=PortFitImage(butPic2(g),14,14)	;no life icon shipped: a tiny version of the sprite
	EndIf
Next
End Function

Function portRosterCount()
If PortCheat(3) Then Return characterAmount+portEnemyCount
Return characterAmount
End Function

Function portRoster(slot)
If slot =< characterAmount Then Return slot
Return portEnemy(slot-characterAmount)
End Function

Function portIsEnemy(g)
For i=1 To portEnemyCount
	If portEnemy(i)=g Then Return 1
Next
Return 0
End Function

Function portGuyOpen(g)
If g < 1 Then Return 0
If g =< characterAmount Then Return characterOpen(g)
If PortCheat(3) Then Return portIsEnemy(g)
Return 0
End Function

;standing sprite that fits a 48x54 tile
Function portThumb(g)
If portPic(g)=0 Then portPic(g)=PortFitImage(butPic2(g),46,54)
Return portPic(g)
End Function

Function portRandomGuy()
Repeat
	g=portRoster(Rand(1,portRosterCount()))
Until portGuyOpen(g)
Return g
End Function

Function portNextGuy(g,di)
c=portRosterCount()
s=1
For i=1 To c
	If portRoster(i)=g Then s=i
Next
Repeat
	s=s+di
	If s > c Then s=1
	If s < 1 Then s=c
Until portGuyOpen(portRoster(s))
Return portRoster(s)
End Function

;the setting was switched off while somebody had an enemy: back to ryu
Function portCheckGuys()
For i=1 To 4
	If curGuy(i) > characterAmount And portGuyOpen(curGuy(i))=0 Then curGuy(i)=1
Next
End Function

Function portRosterLayout()
For b=1 To 49
	xBut(b)=-100 : yBut(b)=-100 : wBut(b)=0 : hBut(b)=0
Next
c=portRosterCount()
For b=1 To c
	wBut(b)=50 : hBut(b)=60
	If b =< characterAmount Then
		xBut(b)=320-characterAmount*25+(b-1)*50 : yBut(b)=45
		If c > characterAmount Then yBut(b)=38
	Else
		xBut(b)=320-portEnemyCount*25+(b-characterAmount-1)*50 : yBut(b)=102
	EndIf
Next
End Function

;enemies have values made for the CPU (slow, cannot jump, never fall). In the hands of a player
;they must be able to move and to be beaten.
Function portTuneEnemy(n)
zStone(n)=0 : zUngrabable(n)=0
If zJumpLimit(n) < 20 Then zJumpLimit(n)=20
If zDtopSpeed(n) < 1.8 Then zDtopSpeed(n)=1.8 : zTopSpeed(n)=1.8
If zBlockFull(n) > 80 Then zBlockFull(n)=80 : zBlockLife(n)=80
If curGuy(n) <> 51 Then enemyDownReach(n) : itHand(n)
zNoAirSpecial(n)=0 : zBlowDist(n,5)=40	;up + special is a real jump now: the CPU may use it to get back on the stage
End Function

;block picture of the enemies that have no zblock1.bmp (n = character, called by loadPics)
Function portGuardPic(n)
z1=0 : z2=1
Select n
	Case 30:z1=3		;pig ducks behind his arms
	Case 31:z1=6:z2=3	;alien curls up
	Case 32:z1=6:z2=4	;foot clan, arm in front of the face
	Case 35:z1=1:z2=0	;red horns holds the shield in front
	Case 39:z1=6:z2=2	;thief, arm up
	Case 40:z1=6:z2=4	;turtle in the shell
	Case 38			;bowser turns the spikes of his shell to the rival
		zpic(n,13,1)=zpic_(n,1,0) : zpic_(n,13,1)=zpic(n,1,0)
End Select
If z1 > 0 Then zpic(n,13,1)=zpic(n,z1,z2) : zpic_(n,13,1)=zpic_(n,z1,z2)
End Function

Function portGuyName$(g)
Select g
	Case 11: Return "bayu"
	Case 30: Return "pig"
	Case 31: Return "alien"
	Case 32: Return "foot clan"
	Case 33: Return "shredder"
	Case 34: Return "thug"
	Case 35: Return "red horns"
	Case 38: Return "bowser"
	Case 39: Return "thief"
	Case 40: Return "turtle"
	Case 42: Return "joker"
	Case 44: Return "venom"
	Case 51: Return "gray ninja"
End Select
If g > 0 And g < 11 Then Return olHeroName$(g)
Return "?"
End Function

;----------- credits ---------------------------------------------------------------
; Main menu > credits, and after the last adventure stage. Any button, tap or ESC leaves.
Dim portCr$(80), portCrType(80)
Global portCrN

Function portCrAdd(ty,s$)
portCrN=portCrN+1
portCr$(portCrN)=s$ : portCrType(portCrN)=ty
End Function

Function portCredits()
; types: 1 heading, 2 big name, 3 text, 4 link, 0 empty line
portCrN=0
portCrAdd(1,"original game")
portCrAdd(2,"multihero 0.96")
portCrAdd(3,"Copyright (C) MHman")
portCrAdd(3,"Creator of MultiHero: MHman")
portCrAdd(3,"Written in Blitz3D, source released as 0.96 SHARED")
portCrAdd(3,"All rights to the original game stay with MHman")
portCrAdd(0,"")
portCrAdd(1,"android, web and pc port")
portCrAdd(2,"richardyusan")
portCrAdd(4,"github.com/richardyusan/multihero-android")
portCrAdd(4,"github.com/richardyusan/multihero-web")
portCrAdd(4,"github.com/richardyusan/multihero-online")
portCrAdd(3,"Touch controls, online multiplayer, enemy moves")
portCrAdd(3,"Port code: MIT License")
portCrAdd(0,"")
portCrAdd(1,"new fighter")
portCrAdd(2,"bayu")
portCrAdd(3,"Original character of this port")
portCrAdd(0,"")
portCrAdd(1,"characters")
portCrAdd(3,"MultiHero is a free, non-commercial fan game.")
portCrAdd(3,"Third-party characters, names, sprites and sounds")
portCrAdd(3,"belong to their respective owners. This project is")
portCrAdd(3,"not affiliated with or endorsed by any of them.")
portCrAdd(0,"")
portCrAdd(1,"software used")
portCrAdd(3,"Mbed TLS - Apache License 2.0")
portCrAdd(3,"Android NDK native_app_glue - Apache License 2.0")
portCrAdd(3,"Mozilla CA certificates - MPL 2.0")
portCrAdd(3,"DejaVu Sans Mono - Bitstream Vera / DejaVu license")
portCrAdd(0,"")
portCrAdd(2,"thank you for playing!")

While GetKey() : Wend
FlushKeys() : FlushMouse()
bayuPic=LoadImage("gfx\11\zsuperpic.bmp")
y#=380
done=0
fr=0
Repeat
	WaitTimer(frameTimer)
	Cls
	If backg1 <> 0 Then DrawImage backg1,0,0
	Color 10,10,24 : Rect 70,0,500,480,1
	Color 255,200,60 : Rect 70,0,2,480,1 : Rect 568,0,2,480,1
	yy=Int(y)
	For i=1 To portCrN
		h=20
		Select portCrType(i)
		Case 1
			h=30
			If yy > -30 And yy < 480 Then
				Color 70,80,190 : Rect 170,yy+18,300,2,1
				olSmallC(320,yy+1,Upper(portCr$(i)),255,205,80)
			EndIf
		Case 2
			h=32
			If yy > -30 And yy < 480 Then
				Color 128,134,170 : Rect 150,yy+3,340,22,1
				fontType=1 : pri priW(portCr$(i)),yy+5,portCr$(i)
			EndIf
			If portCr$(i)="bayu" And bayuPic <> 0 Then
				If yy > -150 And yy < 480 Then DrawImage bayuPic,320-ImageWidth(bayuPic)/2,yy+30
				h=h+ImageHeight(bayuPic)+6
			EndIf
		Case 3
			If yy > -30 And yy < 480 Then olSmallC(320,yy,portCr$(i),225,225,235)
		Case 4
			If yy > -30 And yy < 480 Then olSmallC(320,yy,portCr$(i),120,220,255)
		Default
			h=26
		End Select
		yy=yy+h
	Next
	If yy < 200 Then done=1
	y=y-.8
	fr=fr+1
	If fr > 20 Then
		If portAnyPress() Or KeyHit(1) Or KeyHit(28) Or KeyHit(57) Or MouseHit(1) Then done=1
	EndIf
	Flip
Until done
If bayuPic <> 0 Then FreeImage bayuPic
fontType=1
FlushKeys() : FlushMouse()
End Function
