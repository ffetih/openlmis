<?xml version="1.0" encoding="UTF-8"?>
<!--
	Tables for the stylesheet of OpenXava, which stops at them. In JasperReports 6 a table is
	<componentElement><reportElement/><jr:table>, in version 7 it is
	<element kind="component"><component kind="table">.
-->
<xsl:stylesheet version="1.0"
	xmlns:xsl="http://www.w3.org/1999/XSL/Transform"
	xmlns:jr="http://jasperreports.sourceforge.net/jasperreports"
	xmlns:c="http://jasperreports.sourceforge.net/jasperreports/components"
	exclude-result-prefixes="jr c">

<xsl:import href="jrxml6to7.xsl"/>

<xsl:template match="jr:componentElement[c:table]">
	<xsl:call-template name="element"><xsl:with-param name="kind" select="'component'"/></xsl:call-template>
</xsl:template>

<xsl:template match="c:table">
	<component kind="table">
		<xsl:apply-templates select="@*" mode="attribute"/>
		<xsl:apply-templates/>
	</component>
</xsl:template>

<xsl:template match="c:column">
	<column kind="single">
		<xsl:apply-templates select="@*" mode="attribute"/>
		<xsl:apply-templates/>
	</column>
</xsl:template>

<xsl:template match="c:columnGroup">
	<column kind="group">
		<xsl:apply-templates select="@*" mode="attribute"/>
		<xsl:apply-templates/>
	</column>
</xsl:template>

<xsl:template match="c:tableHeader | c:tableFooter | c:columnHeader | c:columnFooter | c:detailCell">
	<xsl:element name="{local-name()}">
		<xsl:apply-templates select="@*" mode="attribute"/>
		<xsl:apply-templates/>
	</xsl:element>
</xsl:template>

<!-- The language of Oracle is gone. It was only a name here, the queries are plain SQL for PostgreSQL. -->
<xsl:template match="jr:queryString/@language[. = 'plsql' or . = 'plSql']" mode="attribute"/>

</xsl:stylesheet>
