<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <title>BiblioTech – <c:out value="${empty livreId ? 'Nouveau livre' : 'Modifier le livre'}"/></title>
    <style>.erreur { color: #b00; font-size: 0.9em; }</style>
</head>
<body>
    <h1><c:out value="${empty livreId ? 'Nouveau livre' : 'Modifier le livre'}"/></h1>

    <c:choose>
        <c:when test="${empty livreId}">
            <c:url var="action" value="/livres"/>
        </c:when>
        <c:otherwise>
            <c:url var="action" value="/livres/${livreId}"/>
        </c:otherwise>
    </c:choose>

    <form method="post" action="${action}">
        <p>
            <label>Titre :<br>
                <input type="text" name="titre" value="<c:out value='${titre}'/>">
            </label>
            <c:if test="${not empty erreurs.titre}"><br><span class="erreur"><c:out value="${erreurs.titre}"/></span></c:if>
        </p>
        <p>
            <label>Auteur :<br>
                <input type="text" name="auteur" value="<c:out value='${auteur}'/>">
            </label>
            <c:if test="${not empty erreurs.auteur}"><br><span class="erreur"><c:out value="${erreurs.auteur}"/></span></c:if>
        </p>
        <p>
            <label>Année de publication :<br>
                <input type="number" name="anneePublication" value="<c:out value='${anneePublication}'/>">
            </label>
            <c:if test="${not empty erreurs.anneePublication}"><br><span class="erreur"><c:out value="${erreurs.anneePublication}"/></span></c:if>
        </p>
        <p>
            <label>Exemplaires (total) :<br>
                <input type="number" name="exemplairesTotal" value="<c:out value='${exemplairesTotal}'/>">
            </label>
            <c:if test="${not empty erreurs.exemplairesTotal}"><br><span class="erreur"><c:out value="${erreurs.exemplairesTotal}"/></span></c:if>
        </p>

        <%-- Le champ "disponibles" n'existe qu'en modification : à la création, disponibles = total --%>
        <c:if test="${not empty livreId}">
            <p>
                <label>Exemplaires disponibles :<br>
                    <input type="number" name="exemplairesDisponibles" value="<c:out value='${exemplairesDisponibles}'/>">
                </label>
                <c:if test="${not empty erreurs.exemplairesDisponibles}"><br><span class="erreur"><c:out value="${erreurs.exemplairesDisponibles}"/></span></c:if>
            </p>
        </c:if>

        <button type="submit">Enregistrer</button>
        <a href="<c:url value='/livres'/>">Annuler</a>
    </form>
</body>
</html>