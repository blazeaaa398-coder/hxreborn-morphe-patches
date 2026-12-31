/*
 * Copyright © 2026 hxreborn
 * https://github.com/hxreborn/morphe-patches
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to
 * this code.
 */
package app.hxreborn.extension.deepseek.instructions;

import app.hxreborn.extension.deepseek.PatchSettings;

@SuppressWarnings("unused")
public final class CustomInstructions {

    static final String SEPARATOR = "\n\n";

    static final int MAX_LENGTH = 2000;

    private CustomInstructions() {
    }

    public static String withoutInstructions(String question, Integer parentMessageId) {
        if (question == null || parentMessageId != null) {
            return question;
        }
        int length = InstructionsHistory.lengthAtStartOf(question);
        return (length == 0) ? question : question.substring(Math.min(question.length(), length + SEPARATOR.length()));
    }

    public static String prefixEdited(Integer parentMessageId, String prompt) {
        return prefix(prompt, parentMessageId, null);
    }

    public static String prefix(String prompt, Integer parentMessageId, String action) {
        if (prompt == null || parentMessageId != null || action != null) {
            return prompt;
        }
        String instructions = PatchSettings.activeText(PatchSettings.CUSTOM_INSTRUCTIONS);
        if (instructions.isEmpty() || InstructionsHistory.lengthAtStartOf(prompt) > 0) {
            return prompt;
        }
        return instructions + SEPARATOR + prompt;
    }

    static String saved() {
        return PatchSettings.text(PatchSettings.CUSTOM_INSTRUCTIONS);
    }

    static boolean save(String typed) {
        String previous = saved();
        String instructions = normalize(typed);
        if (PatchSettings.setTexts(PatchSettings.CUSTOM_INSTRUCTIONS, instructions,
                PatchSettings.CUSTOM_INSTRUCTIONS_HISTORY, InstructionsHistory.including(previous, instructions))) {
            return true;
        }
        PatchSettings.setText(PatchSettings.CUSTOM_INSTRUCTIONS, previous);
        return false;
    }

    static String normalize(String typed) {
        String trimmed = typed.trim();
        return (trimmed.length() > MAX_LENGTH) ? trimmed.substring(0, MAX_LENGTH).trim() : trimmed;
    }

    static String summary(String saved) {
        return saved.replaceAll("\\s+", " ");
    }

}
