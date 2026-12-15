<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <title>BiblioTech – Livre</title>
    <style>.erreur { color: #b00020; display: block; font-size: 0.9em; }</style>
</head>
<body>
    <c:choose>
        <c:when test="${empty livreId}">
            <h1>Ajouter un livre</h1>
            <c:url var="action" value="/livres" />
        </c:when>
        <c:otherwise>
            <h1>Modifier le livre</h1>
            <c:url var="action" value="/livres/${livreId}" />
        </c:otherwise>
    </c:choose>

    <c:if test="${not empty errors.global}">
        <p class="erreur"><c:out value="${errors.global}" /></p>
    </c:if>

    <form method="post" action="<c:out value='${action}'/>">
        <p>
            <label>Titre<br>
                <input type="text" name="titre" value="<c:out value='${form.titre}'/>">
            </label>
            <c:if test="${not empty errors.titre}"><span class="erreur"><c:out value="${errors.titre}" /></span></c:if>
        </p>
        <p>
            <label>Auteur<br>
                <input type="text" name="auteur" value="<c:out value='${form.auteur}'/>">
            </label>
            <c:if test="${not empty errors.auteur}"><span class="erreur"><c:out value="${errors.auteur}" /></span></c:if>
        </p>
        <p>
            <label>Année de publication<br>
                <input type="text" name="anneePublication" value="<c:out value='${form.anneePublication}'/>">
            </label>
            <c:if test="${not empty errors.anneePublication}"><span class="erreur"><c:out value="${errors.anneePublication}" /></span></c:if>
        </p>
        <p>
            <label>Exemplaires (total)<br>
                <input type="text" name="exemplairesTotal" value="<c:out value='${form.exemplairesTotal}'/>">
            </label>
            <c:if test="${not empty errors.exemplairesTotal}"><span class="erreur"><c:out value="${errors.exemplairesTotal}" /></span></c:if>
        </p>
        <c:if test="${not empty livreId}">
            <p>
                <label>Exemplaires disponibles<br>
                    <input type="text" name="exemplairesDisponibles" value="<c:out value='${form.exemplairesDisponibles}'/>">
                </label>
                <c:if test="${not empty errors.exemplairesDisponibles}"><span class="erreur"><c:out value="${errors.exemplairesDisponibles}" /></span></c:if>
            </p>
        </c:if>
        <button type="submit">Enregistrer</button>
        <a href="<c:url value='/livres'/>">Annuler</a>
    </form>
</body>
</html>