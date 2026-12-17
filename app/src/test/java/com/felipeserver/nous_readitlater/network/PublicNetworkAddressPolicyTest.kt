package com.felipeserver.nous_readitlater.network

import okhttp3.Dns
import org.junit.Assert.*
import org.junit.Test
import java.net.InetAddress
import java.net.UnknownHostException

class PublicNetworkAddressPolicyTest {
    private fun address(value: String): InetAddress = InetAddress.getByName(value)

    @Test fun acceptsGlobalUnicastIpv4AndIpv6() {
        assertTrue(PublicNetworkAddressPolicy.isPublic(address("8.8.8.8")))
        assertTrue(PublicNetworkAddressPolicy.isPublic(address("2001:4860:4860::8888")))
    }

    @Test fun rejectsPrivateLoopbackLinkLocalAndSpecialUseRanges() {
        listOf(
            "0.0.0.0", "10.0.0.1", "100.64.0.1", "127.0.0.1", "169.254.169.254",
            "172.16.0.1", "192.168.1.1", "192.0.2.1", "198.18.0.1",
            "198.51.100.1", "203.0.113.1", "224.0.0.1", "255.255.255.255",
            "::1", "fc00::1", "fe80::1", "ff02::1", "2001:db8::1", "2002::1",
            "::ffff:127.0.0.1",
        ).forEach { value ->
            assertFalse("$value must not be a public destination", PublicNetworkAddressPolicy.isPublic(address(value)))
        }
    }

    @Test fun rejectsEmptyMixedAndLocalDnsAnswers() {
        fun dns(vararg values: String) = PublicNetworkDns(object : Dns {
            override fun lookup(hostname: String): List<InetAddress> = values.map(::address)
        })
        assertEquals(listOf(address("8.8.8.8")), dns("8.8.8.8").lookup("public.example.com"))
        assertTrue(runCatching { dns().lookup("empty.example.com") }.exceptionOrNull() is UnknownHostException)
        assertTrue(runCatching {
            dns("8.8.8.8", "127.0.0.1").lookup("mixed.example.com")
        }.exceptionOrNull() is UnknownHostException)
        assertTrue(runCatching {
            dns("192.168.1.1").lookup("private.example.com")
        }.exceptionOrNull() is UnknownHostException)
    }

    @Test fun rejectsLocalOnlyHostnamesEvenWhenResolverReturnsPublicAddress() {
        val dns = PublicNetworkDns(object : Dns {
            override fun lookup(hostname: String): List<InetAddress> = listOf(address("8.8.8.8"))
        })
        listOf("localhost", "printer.local", "service.internal", "device.test").forEach { host ->
            assertTrue(host, runCatching { dns.lookup(host) }.exceptionOrNull() is UnknownHostException)
        }
    }
}
