/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package xyz.kyngs.librelogin.common.util;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Matches an address against a list of IP literals and CIDR ranges.
 */
public final class IpWhitelist {

    // Only these reach InetAddress#getByName, so a host name in the config never causes a DNS lookup
    private static final Pattern IPV4 = Pattern.compile("((25[0-5]|2[0-4]\\d|1?\\d?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1?\\d?\\d)");
    private static final Pattern IPV6 = Pattern.compile("[0-9a-fA-F]*:[0-9a-fA-F:.]*");

    private IpWhitelist() {
    }

    /**
     * @return true if the address matches one of the entries. Entries which are not an IP literal or a CIDR range are ignored.
     */
    public static boolean contains(List<String> entries, InetAddress address) {
        for (var entry : entries) {
            if (matches(entry.trim(), address.getAddress())) return true;
        }
        return false;
    }

    private static boolean matches(String entry, byte[] address) {
        var slash = entry.indexOf('/');
        var host = slash < 0 ? entry : entry.substring(0, slash);

        if (!IPV4.matcher(host).matches() && !IPV6.matcher(host).matches()) return false;

        try {
            var network = InetAddress.getByName(host).getAddress();
            if (network.length != address.length) return false;

            var prefix = slash < 0 ? network.length * 8 : Integer.parseInt(entry.substring(slash + 1));
            if (prefix < 0 || prefix > network.length * 8) return false;

            var fullBytes = prefix / 8;
            if (!Arrays.equals(network, 0, fullBytes, address, 0, fullBytes)) return false;

            var remaining = prefix % 8;
            if (remaining == 0) return true;

            var mask = 0xFF << (8 - remaining);
            return (network[fullBytes] & mask) == (address[fullBytes] & mask);
        } catch (UnknownHostException | NumberFormatException e) {
            return false;
        }
    }
}
