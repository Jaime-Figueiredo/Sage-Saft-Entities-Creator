; V1toV2: Removed #NoEnv  ; Recommended for performance and compatibility with future AutoHotkey releases.
; #Warn  ; Enable warnings to assist with detecting common errors.
#SingleInstance force

SendMode("Input")  ; Recommended for new scripts due to its superior speed and reliability.
SetWorkingDir(A_ScriptDir)  ; Ensures a consistent starting directory.

#x::ExitApp
F9::

{ ; V1toV2: Added bracket
global ; V1toV2: Made function global

FileEncoding("UTF-8")

Text := FileRead("Entities_report.txt")

Loop Parse, Text, "`n", "`r"
{
	linha := StrSplit(A_LoopField, ";")

	nif := strReplace(linha[1], "`"", "")
	collective := strReplace(linha[2], "`"", "")
	account := strReplace(linha[3], "`"", "")
	name := strReplace(linha[4], "`"", "")
	
	Send(nif)
	Sleep(100)
	
	Send("{Tab}")
	Sleep(100)
	
	Send(name)
	Sleep(100)
	
	Loop 6 {
	Send("{Tab}")
	Sleep(100)
	}
	if (collective=="true")
	{
	Send("c")
	Sleep(100)
	}else{
	Send("s")
	Sleep(100)
	}
	Send("{Tab}")
	Sleep(100)
	Send("{Tab}")
	Sleep(100)
	Send("{F4}")
	Sleep(500)
	Send("^{Ins}")
	Sleep(1000)
	Send(account)
	Sleep(100)
	Send("{Tab}")
	Sleep(100)
	Send(name)
	Sleep(100)
	Send("^{Enter}")
	Sleep(500)
	Send("{Esc}")
	Sleep(500)
	Send(account)
	Sleep(100)
	Send("{Enter}")
	Sleep(100)
	Send("{Enter}")
	Sleep(500)
	Send("^{Enter}")
	Sleep(1000)
	Send("^{Ins}")
	Sleep(1000)
}
} ; V1toV2: Added bracket in the end