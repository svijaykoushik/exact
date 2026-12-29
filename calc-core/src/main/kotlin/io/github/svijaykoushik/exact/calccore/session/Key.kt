// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/Calculator.ViewModels/Common/NumbersAndOperatorsEnum.cs, src/Calculator/Views/NumberPad.xaml, CalculatorStandardOperators.xaml, CalculatorScientificOperators.xaml

package io.github.svijaykoushik.exact.calccore.session

import io.github.svijaykoushik.exact.calccore.engine.Command

/**
 * The keys of the standard and scientific calculators (`NumbersAndOperatorsEnum` members used by the number pad, the
 * standard operators and the scientific operators). Each key is one engine command. The second-function and
 * hyperbolic toggles of the scientific keypad are screen state in Microsoft's app; a screen picks the key (for
 * example [ArcSin] for 2nd+sin) and the session only receives that key. The programmer keys (hex digits, bitwise
 * operations, shifts and rotates) follow the scientific ones; the radix, the word size and bit flipping are session
 * operations of their own, not keys.
 */
enum class Key(internal val command: Int) {
    Zero(Command.Command0), One(Command.Command1), Two(Command.Command2), Three(Command.Command3), Four(Command.Command4),
    Five(Command.Command5), Six(Command.Command6), Seven(Command.Command7), Eight(Command.Command8), Nine(Command.Command9),
    Decimal(Command.CommandPNT),

    Add(Command.CommandADD), Subtract(Command.CommandSUB), Multiply(Command.CommandMUL), Divide(Command.CommandDIV),
    Equals(Command.CommandEQU), Negate(Command.CommandSIGN), Percent(Command.CommandPERCENT),
    Reciprocal(Command.CommandREC), Square(Command.CommandSQR), SquareRoot(Command.CommandSQRT),
    Clear(Command.CommandCLEAR), ClearEntry(Command.CommandCENTR), Backspace(Command.CommandBACK),

    // scientific
    OpenParenthesis(Command.CommandOPENP), CloseParenthesis(Command.CommandCLOSEP),
    Pi(Command.CommandPI), Euler(Command.CommandEuler), Random(Command.CommandRand),
    Exp(Command.CommandEXP), Factorial(Command.CommandFAC), Mod(Command.CommandMOD),
    Cube(Command.CommandCUB), CubeRoot(Command.CommandCUBEROOT),
    Power(Command.CommandPWR), YRoot(Command.CommandROOT),
    TenPowerX(Command.CommandPOW10), TwoPowerX(Command.CommandPOW2), EPowerX(Command.CommandPOWE),
    Log(Command.CommandLOG), Ln(Command.CommandLN), LogBaseY(Command.CommandLogBaseY),
    Abs(Command.CommandAbs), Floor(Command.CommandFloor), Ceil(Command.CommandCeil), Dms(Command.CommandDMS),
    Sin(Command.CommandSIN), Cos(Command.CommandCOS), Tan(Command.CommandTAN),
    Sec(Command.CommandSEC), Csc(Command.CommandCSC), Cot(Command.CommandCOT),
    ArcSin(Command.CommandASIN), ArcCos(Command.CommandACOS), ArcTan(Command.CommandATAN),
    ArcSec(Command.CommandASEC), ArcCsc(Command.CommandACSC), ArcCot(Command.CommandACOT),
    Sinh(Command.CommandSINH), Cosh(Command.CommandCOSH), Tanh(Command.CommandTANH),
    Sech(Command.CommandSECH), Csch(Command.CommandCSCH), Coth(Command.CommandCOTH),
    ArcSinh(Command.CommandASINH), ArcCosh(Command.CommandACOSH), ArcTanh(Command.CommandATANH),
    ArcSech(Command.CommandASECH), ArcCsch(Command.CommandACSCH), ArcCoth(Command.CommandACOTH),
    Degrees(Command.CommandDEG), Radians(Command.CommandRAD), Grads(Command.CommandGRAD),
    FToE(Command.CommandFE),

    // programmer: `NumbersAndOperatorsEnum` A to F, And, Or, Xor, Nand, Nor, Not, Lsh, Rsh, RshL, RoL, RoR, RoLC, RoRC
    HexA(Command.CommandA), HexB(Command.CommandB), HexC(Command.CommandC),
    HexD(Command.CommandD), HexE(Command.CommandE), HexF(Command.CommandF),
    And(Command.CommandAnd), Or(Command.CommandOR), Xor(Command.CommandXor),
    Nand(Command.CommandNand), Nor(Command.CommandNor), Not(Command.CommandNot),
    LeftShift(Command.CommandLSHF), RightShift(Command.CommandRSHF), LogicalRightShift(Command.CommandRSHFL),
    RotateLeft(Command.CommandROL), RotateRight(Command.CommandROR),
    RotateLeftCarry(Command.CommandROLC), RotateRightCarry(Command.CommandRORC),

    ;

    companion object {
        /** The digit keys 0 to 9. */
        val decimalDigits: Set<Key> = linkedSetOf(Zero, One, Two, Three, Four, Five, Six, Seven, Eight, Nine)

        /** The digit keys of a radix, as `ProgrammerRadixPanel` enables them. */
        fun digitsOf(radix: Radix): Set<Key> = when (radix) {
            Radix.Binary -> linkedSetOf(Zero, One)
            Radix.Octal -> linkedSetOf(Zero, One, Two, Three, Four, Five, Six, Seven)
            Radix.Decimal -> decimalDigits
            Radix.Hexadecimal -> decimalDigits + linkedSetOf(HexA, HexB, HexC, HexD, HexE, HexF)
        }

        internal val hexLetters: Set<Key> = linkedSetOf(HexA, HexB, HexC, HexD, HexE, HexF)
    }
}
