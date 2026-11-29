package com.example.data.protocol

import android.content.Context
import android.hardware.ConsumerIrManager
import com.example.model.IrBrandProfile
import com.example.model.RemoteCommand

class IrBlasterClient(context: Context) {

    private val irManager: ConsumerIrManager? =
        context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    val hasIrEmitter: Boolean
        get() = runCatching { irManager?.hasIrEmitter() == true }.getOrDefault(false)

    fun sendCommand(brand: IrBrandProfile, command: RemoteCommand): Result<Unit> {
        val manager = irManager
        if (manager == null || !hasIrEmitter) {
            return Result.failure(IllegalStateException("No IR blaster hardware on this device"))
        }

        val frame = lookupIrFrame(brand, command)
            ?: return Result.failure(UnsupportedOperationException("IR code unavailable for $command"))

        return runCatching {
            val pattern = when (frame.protocol) {
                IrProtocol.NEC -> encodeNec(frame.address, frame.command)
                IrProtocol.SAMSUNG32 -> encodeSamsung32(frame.address, frame.command)
                IrProtocol.SONY12 -> encodeSony12(frame.address, frame.command)
            }
            manager.transmit(frame.frequencyHz, pattern)
        }
    }

    private enum class IrProtocol { NEC, SAMSUNG32, SONY12 }

    private data class IrFrame(
        val protocol: IrProtocol,
        val frequencyHz: Int,
        val address: Int,
        val command: Int
    )

    private fun lookupIrFrame(brand: IrBrandProfile, command: RemoteCommand): IrFrame? {
        val normalized = when (command) {
            RemoteCommand.SCROLL_UP -> RemoteCommand.DPAD_UP
            RemoteCommand.SCROLL_DOWN -> RemoteCommand.DPAD_DOWN
            else -> command
        }
        return lookupNormalizedIrFrame(brand, normalized)
    }

    private fun lookupNormalizedIrFrame(brand: IrBrandProfile, command: RemoteCommand): IrFrame? {
        return when (brand) {
            IrBrandProfile.SAMSUNG -> {
                val code = when (command) {
                    RemoteCommand.POWER -> 0x02
                    RemoteCommand.VOLUME_UP -> 0x07
                    RemoteCommand.VOLUME_DOWN -> 0x0B
                    RemoteCommand.MUTE -> 0x0F
                    RemoteCommand.CHANNEL_UP -> 0x12
                    RemoteCommand.CHANNEL_DOWN -> 0x10
                    RemoteCommand.DPAD_UP -> 0x60
                    RemoteCommand.DPAD_DOWN -> 0x61
                    RemoteCommand.DPAD_LEFT -> 0x65
                    RemoteCommand.DPAD_RIGHT -> 0x62
                    RemoteCommand.DPAD_OK, RemoteCommand.ENTER -> 0x68
                    RemoteCommand.BACK -> 0x58
                    RemoteCommand.HOME -> 0x79
                    RemoteCommand.MENU -> 0x1A
                    RemoteCommand.INFO -> 0x1F
                    RemoteCommand.INPUT_SOURCE -> 0x01
                    RemoteCommand.PLAY_PAUSE -> 0x47
                    RemoteCommand.REWIND -> 0x45
                    RemoteCommand.FAST_FORWARD -> 0x48
                    RemoteCommand.NUM_0 -> 0x11
                    RemoteCommand.NUM_1 -> 0x04
                    RemoteCommand.NUM_2 -> 0x05
                    RemoteCommand.NUM_3 -> 0x06
                    RemoteCommand.NUM_4 -> 0x08
                    RemoteCommand.NUM_5 -> 0x09
                    RemoteCommand.NUM_6 -> 0x0A
                    RemoteCommand.NUM_7 -> 0x0C
                    RemoteCommand.NUM_8 -> 0x0D
                    RemoteCommand.NUM_9 -> 0x0E
                    else -> return null
                }
                IrFrame(IrProtocol.SAMSUNG32, 38000, 0x07, code)
            }

            IrBrandProfile.LG -> {
                val code = when (command) {
                    RemoteCommand.POWER -> 0x08
                    RemoteCommand.VOLUME_UP -> 0x02
                    RemoteCommand.VOLUME_DOWN -> 0x03
                    RemoteCommand.MUTE -> 0x09
                    RemoteCommand.CHANNEL_UP -> 0x00
                    RemoteCommand.CHANNEL_DOWN -> 0x01
                    RemoteCommand.DPAD_UP -> 0x40
                    RemoteCommand.DPAD_DOWN -> 0x41
                    RemoteCommand.DPAD_LEFT -> 0x07
                    RemoteCommand.DPAD_RIGHT -> 0x06
                    RemoteCommand.DPAD_OK, RemoteCommand.ENTER -> 0x44
                    RemoteCommand.BACK -> 0x28
                    RemoteCommand.HOME -> 0x7C
                    RemoteCommand.MENU -> 0x43
                    RemoteCommand.INFO -> 0xAA
                    RemoteCommand.INPUT_SOURCE -> 0x0B
                    RemoteCommand.PLAY_PAUSE -> 0xB0
                    RemoteCommand.REWIND -> 0x8F
                    RemoteCommand.FAST_FORWARD -> 0x8E
                    RemoteCommand.NUM_0 -> 0x10
                    RemoteCommand.NUM_1 -> 0x11
                    RemoteCommand.NUM_2 -> 0x12
                    RemoteCommand.NUM_3 -> 0x13
                    RemoteCommand.NUM_4 -> 0x14
                    RemoteCommand.NUM_5 -> 0x15
                    RemoteCommand.NUM_6 -> 0x16
                    RemoteCommand.NUM_7 -> 0x17
                    RemoteCommand.NUM_8 -> 0x18
                    RemoteCommand.NUM_9 -> 0x19
                    else -> return null
                }
                IrFrame(IrProtocol.NEC, 38000, 0x04, code)
            }

            IrBrandProfile.SONY -> {
                val code = when (command) {
                    RemoteCommand.POWER -> 0x15
                    RemoteCommand.VOLUME_UP -> 0x12
                    RemoteCommand.VOLUME_DOWN -> 0x13
                    RemoteCommand.MUTE -> 0x14
                    RemoteCommand.CHANNEL_UP -> 0x10
                    RemoteCommand.CHANNEL_DOWN -> 0x11
                    RemoteCommand.DPAD_UP -> 0x74
                    RemoteCommand.DPAD_DOWN -> 0x75
                    RemoteCommand.DPAD_LEFT -> 0x34
                    RemoteCommand.DPAD_RIGHT -> 0x33
                    RemoteCommand.DPAD_OK, RemoteCommand.ENTER -> 0x65
                    RemoteCommand.BACK -> 0x62
                    RemoteCommand.HOME -> 0x60
                    RemoteCommand.MENU -> 0x60
                    RemoteCommand.INFO -> 0x3A
                    RemoteCommand.INPUT_SOURCE -> 0x25
                    RemoteCommand.NUM_0 -> 0x09
                    RemoteCommand.NUM_1 -> 0x00
                    RemoteCommand.NUM_2 -> 0x01
                    RemoteCommand.NUM_3 -> 0x02
                    RemoteCommand.NUM_4 -> 0x03
                    RemoteCommand.NUM_5 -> 0x04
                    RemoteCommand.NUM_6 -> 0x05
                    RemoteCommand.NUM_7 -> 0x06
                    RemoteCommand.NUM_8 -> 0x07
                    RemoteCommand.NUM_9 -> 0x08
                    else -> return null
                }
                IrFrame(IrProtocol.SONY12, 40000, 0x01, code)
            }

            IrBrandProfile.ROKU -> {
                val code = when (command) {
                    RemoteCommand.POWER -> 0x17
                    RemoteCommand.VOLUME_UP -> 0x1A
                    RemoteCommand.VOLUME_DOWN -> 0x1E
                    RemoteCommand.MUTE -> 0x20
                    RemoteCommand.DPAD_UP -> 0x19
                    RemoteCommand.DPAD_DOWN -> 0x33
                    RemoteCommand.DPAD_LEFT -> 0x1E
                    RemoteCommand.DPAD_RIGHT -> 0x2D
                    RemoteCommand.DPAD_OK, RemoteCommand.ENTER -> 0x2A
                    RemoteCommand.BACK -> 0x66
                    RemoteCommand.HOME -> 0x03
                    RemoteCommand.PLAY_PAUSE -> 0x4C
                    RemoteCommand.REWIND -> 0x2C
                    RemoteCommand.FAST_FORWARD -> 0xAA
                    else -> return null
                }
                IrFrame(IrProtocol.NEC, 38000, 0xC7EA, code)
            }

            IrBrandProfile.VIZIO -> {
                val code = when (command) {
                    RemoteCommand.POWER -> 0x08
                    RemoteCommand.VOLUME_UP -> 0x02
                    RemoteCommand.VOLUME_DOWN -> 0x03
                    RemoteCommand.MUTE -> 0x09
                    RemoteCommand.CHANNEL_UP -> 0x00
                    RemoteCommand.CHANNEL_DOWN -> 0x01
                    RemoteCommand.DPAD_UP -> 0x45
                    RemoteCommand.DPAD_DOWN -> 0x46
                    RemoteCommand.DPAD_LEFT -> 0x47
                    RemoteCommand.DPAD_RIGHT -> 0x48
                    RemoteCommand.DPAD_OK, RemoteCommand.ENTER -> 0x44
                    RemoteCommand.BACK -> 0x28
                    RemoteCommand.HOME -> 0x7C
                    RemoteCommand.INPUT_SOURCE -> 0x0B
                    else -> return null
                }
                IrFrame(IrProtocol.NEC, 38000, 0x04, code)
            }

            IrBrandProfile.HISENSE -> {
                val code = when (command) {
                    RemoteCommand.POWER -> 0x0D
                    RemoteCommand.VOLUME_UP -> 0x44
                    RemoteCommand.VOLUME_DOWN -> 0x43
                    RemoteCommand.MUTE -> 0x0E
                    RemoteCommand.CHANNEL_UP -> 0x48
                    RemoteCommand.CHANNEL_DOWN -> 0x49
                    RemoteCommand.DPAD_UP -> 0x16
                    RemoteCommand.DPAD_DOWN -> 0x17
                    RemoteCommand.DPAD_LEFT -> 0x19
                    RemoteCommand.DPAD_RIGHT -> 0x18
                    RemoteCommand.DPAD_OK, RemoteCommand.ENTER -> 0x15
                    RemoteCommand.BACK -> 0x48
                    RemoteCommand.HOME -> 0x14
                    RemoteCommand.INPUT_SOURCE -> 0x12
                    else -> return null
                }
                IrFrame(IrProtocol.NEC, 38000, 0xBF, code)
            }

            IrBrandProfile.PHILIPS -> {
                val code = when (command) {
                    RemoteCommand.POWER -> 0x0C
                    RemoteCommand.VOLUME_UP -> 0x10
                    RemoteCommand.VOLUME_DOWN -> 0x11
                    RemoteCommand.MUTE -> 0x0D
                    RemoteCommand.CHANNEL_UP -> 0x20
                    RemoteCommand.CHANNEL_DOWN -> 0x21
                    RemoteCommand.DPAD_UP -> 0x58
                    RemoteCommand.DPAD_DOWN -> 0x59
                    RemoteCommand.DPAD_LEFT -> 0x5A
                    RemoteCommand.DPAD_RIGHT -> 0x5B
                    RemoteCommand.DPAD_OK, RemoteCommand.ENTER -> 0x5C
                    RemoteCommand.BACK -> 0x0A
                    RemoteCommand.HOME -> 0x54
                    RemoteCommand.INPUT_SOURCE -> 0x38
                    else -> return null
                }
                IrFrame(IrProtocol.NEC, 38000, 0x00, code)
            }

            IrBrandProfile.PANASONIC -> {
                val code = when (command) {
                    RemoteCommand.POWER -> 0x3D
                    RemoteCommand.VOLUME_UP -> 0x20
                    RemoteCommand.VOLUME_DOWN -> 0x21
                    RemoteCommand.MUTE -> 0x32
                    RemoteCommand.CHANNEL_UP -> 0x34
                    RemoteCommand.CHANNEL_DOWN -> 0x35
                    RemoteCommand.DPAD_UP -> 0x4A
                    RemoteCommand.DPAD_DOWN -> 0x4B
                    RemoteCommand.DPAD_LEFT -> 0x4E
                    RemoteCommand.DPAD_RIGHT -> 0x4F
                    RemoteCommand.DPAD_OK, RemoteCommand.ENTER -> 0x49
                    RemoteCommand.BACK -> 0xD4
                    RemoteCommand.HOME -> 0xF8
                    RemoteCommand.INPUT_SOURCE -> 0x05
                    else -> return null
                }
                IrFrame(IrProtocol.NEC, 38000, 0x4004, code)
            }

            IrBrandProfile.XIAOMI -> {
                val code = when (command) {
                    RemoteCommand.POWER -> 0x00
                    RemoteCommand.VOLUME_UP -> 0x02
                    RemoteCommand.VOLUME_DOWN -> 0x03
                    RemoteCommand.MUTE -> 0x09
                    RemoteCommand.DPAD_UP -> 0x0A
                    RemoteCommand.DPAD_DOWN -> 0x0B
                    RemoteCommand.DPAD_LEFT -> 0x0C
                    RemoteCommand.DPAD_RIGHT -> 0x0D
                    RemoteCommand.DPAD_OK, RemoteCommand.ENTER -> 0x0E
                    RemoteCommand.BACK -> 0x0F
                    RemoteCommand.HOME -> 0x10
                    RemoteCommand.MENU -> 0x11
                    else -> return null
                }
                IrFrame(IrProtocol.NEC, 38000, 0x0404, code)
            }
        }
    }

    private fun encodeNec(address: Int, command: Int): IntArray {
        val pulses = mutableListOf(9000, 4500)
        val fullAddress = if (address <= 0xFF) {
            (address and 0xFF) or (((address xor 0xFF) and 0xFF) shl 8)
        } else {
            address and 0xFFFF
        }
        val fullCommand = (command and 0xFF) or (((command xor 0xFF) and 0xFF) shl 8)
        val payload = (fullAddress and 0xFFFF) or ((fullCommand and 0xFFFF) shl 16)

        for (bit in 0 until 32) {
            pulses.add(560)
            val isOne = ((payload shr bit) and 1) == 1
            pulses.add(if (isOne) 1690 else 560)
        }
        pulses.add(560)
        return pulses.toIntArray()
    }

    private fun encodeSamsung32(address: Int, command: Int): IntArray {
        val pulses = mutableListOf(4500, 4500)
        val addrByte = address and 0xFF
        val cmdByte = command and 0xFF
        val invCmd = (cmdByte xor 0xFF) and 0xFF
        val payload = addrByte or (addrByte shl 8) or (cmdByte shl 16) or (invCmd shl 24)

        for (bit in 0 until 32) {
            pulses.add(560)
            val isOne = ((payload shr bit) and 1) == 1
            pulses.add(if (isOne) 1690 else 560)
        }
        pulses.add(560)
        return pulses.toIntArray()
    }

    private fun encodeSony12(address: Int, command: Int): IntArray {
        val pulses = mutableListOf(2400, 600)
        val payload = (command and 0x7F) or ((address and 0x1F) shl 7)
        for (bit in 0 until 12) {
            val isOne = ((payload shr bit) and 1) == 1
            pulses.add(if (isOne) 1200 else 600)
            pulses.add(600)
        }
        return pulses.toIntArray()
    }
}
