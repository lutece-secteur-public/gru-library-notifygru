/*
 * Copyright (c) 2002-2026, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.librarynotifygru.rs.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.Method;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

import fr.paris.lutece.plugins.grubusiness.business.notification.Notification;
import fr.paris.lutece.plugins.grubusiness.business.notification.NotifyGruResponse;
import fr.paris.lutece.plugins.librarynotifygru.exception.NotifyGruException;
import fr.paris.lutece.plugins.librarynotifygru.services.StatisticsNotifierService;

/**
 * The answer of the service, that may hold the data of a user or a token, is in no line of the logs at info, warn or error
 */
public class ServiceAnswerNotLoggedTest
{
    private static final String MARKER = "junit-secret-marker";

    private final List<String> _listLines = Collections.synchronizedList( new ArrayList<>( ) );
    private AbstractAppender _appender;
    private HttpServer _server;
    private String _strUrl;
    private volatile int _nStatus;
    private volatile String _strBody;

    @BeforeEach
    void setUp( ) throws IOException
    {
        _server = HttpServer.create( new InetSocketAddress( InetAddress.getLoopbackAddress( ), 0 ), 0 );
        _server.createContext( "/", exchange -> {
            exchange.getRequestBody( ).readAllBytes( );
            byte [ ] body = _strBody.getBytes( StandardCharsets.UTF_8 );
            exchange.getResponseHeaders( ).add( "Content-Type", "application/json" );
            exchange.sendResponseHeaders( _nStatus, body.length );
            exchange.getResponseBody( ).write( body );
            exchange.close( );
        } );
        _server.start( );
        _strUrl = "http://" + _server.getAddress( ).getHostString( ) + ":" + _server.getAddress( ).getPort( ) + "/";
        _appender = new AbstractAppender( "junit", null, null, true, Property.EMPTY_ARRAY )
        {
            @Override
            public void append( LogEvent event )
            {
                if ( event.getLevel( ).isMoreSpecificThan( Level.INFO ) )
                {
                    _listLines.add( event.getLevel( ) + " " + event.getMessage( ).getFormattedMessage( )
                            + ( event.getThrown( ) == null ? "" : ExceptionUtils.getStackTrace( event.getThrown( ) ) ) );
                }
            }
        };
        _appender.start( );
        ( (Logger) LogManager.getRootLogger( ) ).addAppender( _appender );
    }

    @AfterEach
    void tearDown( )
    {
        ( (Logger) LogManager.getRootLogger( ) ).removeAppender( _appender );
        _server.stop( 0 );
    }

    @Test
    void testRefusedNotification( )
    {
        for ( int nStatus : new int [ ] { 400, 500 } )
        {
            answer( nStatus, "{\"message\":\"" + MARKER + "\"}" );
            assertThrows( NotifyGruException.class, this::sendNotification );
            assertErrorWithoutMarker( );
            assertTrue( _listLines.stream( ).anyMatch( line -> line.contains( "response code " + nStatus ) ), _listLines.toString( ) );
        }
    }

    @Test
    void testUnreadableNotificationAnswer( )
    {
        for ( String strBody : List.of( MARKER, "{\"" + MARKER, "[\"" + MARKER + "\"]", "{\"acknowledge\":\"" + MARKER + "\"}", "{\"acknowledge\":{\"status\":\"" + MARKER + "\"}}" ) )
        {
            answer( 200, strBody );
            assertThrows( NotifyGruException.class, this::sendNotification );
            assertErrorWithoutMarker( );
        }
    }

    @Test
    void testUnreadableToken( )
    {
        NotificationTransportApiManagerRest transport = new NotificationTransportApiManagerRest( );
        transport.setHttpTransport( new HttpAccessTransport( ) );
        transport.setApiManagerEndPoint( _strUrl );
        transport.setApiManagerCredentials( "credentials" );

        for ( String strBody : List.of( MARKER, "{\"access_token\":\"" + MARKER, "{\"token\":\"" + MARKER + "\"}" ) )
        {
            answer( 200, strBody );
            assertEquals( "", transport.getToken( ) );
            assertErrorWithoutMarker( );
        }

        answer( 401, MARKER );
        assertThrows( NotifyGruException.class, transport::getToken );
        assertErrorWithoutMarker( );
    }

    @Test
    void testRefusedStatistics( ) throws Exception
    {
        Method method = StatisticsNotifierService.class.getDeclaredMethod( "doProcess", String.class, Notification.class );
        method.setAccessible( true );
        answer( 500, MARKER );

        NotifyGruResponse response = (NotifyGruResponse) method.invoke( new StatisticsNotifierService( ), _strUrl, new Notification( ) );

        assertEquals( NotifyGruResponse.STATUS_ERROR, response.getStatus( ) );
        assertErrorWithoutMarker( );
    }

    private void sendNotification( )
    {
        NotificationTransportRest transport = new NotificationTransportRest( );
        transport.setHttpTransport( new HttpAccessTransport( ) );
        transport.setNotificationEndPoint( _strUrl );
        transport.send( new Notification( ) );
    }

    private void answer( int nStatus, String strBody )
    {
        _listLines.clear( );
        // the errors are counted by address: another address for each answer, so that each error is written
        _strUrl = _strUrl + "a/";
        _nStatus = nStatus;
        _strBody = strBody;
    }

    private void assertErrorWithoutMarker( )
    {
        assertTrue( _listLines.stream( ).anyMatch( line -> line.startsWith( "ERROR" ) ), "An error is written: " + _listLines );
        assertFalse( _listLines.toString( ).contains( MARKER ), _listLines.toString( ) );
    }
}
