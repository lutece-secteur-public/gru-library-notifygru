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
package fr.paris.lutece.plugins.librarynotifygru.exception;

import fr.paris.lutece.util.httpaccess.HttpAccessException;

/**
 * Description of an error for the logs: a message of exception may quote the answer of the service, with the data of a user or a token.
 */
public final class NotifyGruErrors
{
    private static final int MAX_CAUSES = 10;

    private NotifyGruErrors( )
    {
    }

    /**
     * Describes an error without any message.
     *
     * @param error
     *            the error
     * @return the types of the error and of its root cause, and the response code of the service when there is one
     */
    public static String describe( Throwable error )
    {
        Throwable root = error;
        Integer nResponseCode = responseCode( error );

        for ( int i = 0; i < MAX_CAUSES && root.getCause( ) != null; i++ )
        {
            root = root.getCause( );
            nResponseCode = nResponseCode == null ? responseCode( root ) : nResponseCode;
        }

        return error.getClass( ).getName( ) + ( root == error ? "" : ", caused by " + root.getClass( ).getName( ) )
                + ( nResponseCode == null ? "" : ", response code " + nResponseCode );
    }

    private static Integer responseCode( Throwable error )
    {
        return error instanceof HttpAccessException httpError ? httpError.getResponseCode( ) : null;
    }
}
