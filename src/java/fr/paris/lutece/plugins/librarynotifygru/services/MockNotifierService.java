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
package fr.paris.lutece.plugins.librarynotifygru.services;

import fr.paris.lutece.plugins.librarynotifygru.exception.NotifyGruErrors;
import java.util.Arrays;
import java.util.List;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import fr.paris.lutece.plugins.grubusiness.business.notification.EnumNotificationType;
import fr.paris.lutece.plugins.grubusiness.business.notification.Event;
import fr.paris.lutece.plugins.grubusiness.business.notification.Notification;
import fr.paris.lutece.plugins.grubusiness.business.notification.NotifyGruResponse;
import fr.paris.lutece.plugins.grubusiness.service.notification.INotifierServiceProvider;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import fr.paris.lutece.portal.service.util.AppPropertiesService;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class MockNotifierService implements INotifierServiceProvider
{
    private static final Logger LOGGER = LogManager.getLogger( );
    ObjectMapper _mapper = new ObjectMapper( );
    private static final String PROPERTY_NOTIFIER_ENABLED = "library-notifygru.notifier.mock.enabled";

    @Override
    public List<EnumNotificationType> getNotificationTypes( )
    {
        return Arrays.asList( EnumNotificationType.MYDASHBOARD, EnumNotificationType.CUSTOMER_EMAIL, EnumNotificationType.BROADCAST_EMAIL,
                EnumNotificationType.SMS, EnumNotificationType.BACKOFFICE );
    }

    /**
     * Mock process
     * 
     * @param notification
     */
    public NotifyGruResponse process( Notification notification )
    {
        NotifyGruResponse gruResponse = new NotifyGruResponse( );
        gruResponse.setStatus( NotifyGruResponse.STATUS_RECEIVED );

        try
        {
            _mapper.writeValueAsString( notification );
            // never the notification: it holds the data of a user
            LOGGER.info( "[Library notifyGru] Mock notifier: notification received" );

            gruResponse.setStatus( NotifyGruResponse.STATUS_RECEIVED );
            return gruResponse;
        }
        catch( JsonProcessingException e )
        {
            LOGGER.error( "[Library notifyGru] Mock notifier: the notification cannot be written in JSON, " + NotifyGruErrors.describe( e ) );

            gruResponse.setStatus( NotifyGruResponse.STATUS_ERROR );
            Event errorEvent = new Event( );
            errorEvent.setStatus( NotifyGruResponse.STATUS_ERROR );
            errorEvent.setMessage( e.getMessage( ) );
            gruResponse.getErrors( ).add( errorEvent );
            return gruResponse;
        }
    }

    @Override
    public String getName( )
    {
        return this.getClass( ).getName( );
    }

    @Override
    public boolean isEnabled( )
    {
        return AppPropertiesService.getPropertyBoolean( PROPERTY_NOTIFIER_ENABLED, false );
    }
}
